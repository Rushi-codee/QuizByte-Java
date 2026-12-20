package com.example.quizbyte.data.question.ai;

import android.os.Handler;
import android.os.Looper;

import com.example.quizbyte.BuildConfig;
import com.example.quizbyte.data.AppDatabase;
import com.example.quizbyte.data.question.Difficulty;
import com.example.quizbyte.data.question.Question;
import com.example.quizbyte.data.question.QuestionSource;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class AiQuestionSource implements QuestionSource {

    private static final String BASE_URL = "https://generativelanguage.googleapis.com/";
    private static final int MAX_RETRIES = 2;
    private static final long BASE_BACKOFF_MS = 800L;

    private final GeminiApiService apiService;
    private final Handler mainHandler;
    private final Random random;
    private final Set<Call<GeminiResponse>> activeCalls =
            Collections.newSetFromMap(new ConcurrentHashMap<>());

    public AiQuestionSource() {
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(90, TimeUnit.SECONDS)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        this.apiService = retrofit.create(GeminiApiService.class);
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.random = new Random();
    }

    @Override
    public void getQuestions(String subjectId,
                             String subjectName,
                             Difficulty difficulty,
                             int count,
                             Callback callback) {
        String apiKey = BuildConfig.GEMINI_API_KEY;
        if (apiKey == null || apiKey.trim().isEmpty()) {
            postError(callback, "AI key not configured. Add GEMINI_API_KEY to local.properties.");
            return;
        }

        String model = BuildConfig.GEMINI_MODEL != null
                ? BuildConfig.GEMINI_MODEL.trim().replaceFirst("^models/", "")
                : "";
        if (model.isEmpty()) {
            postError(callback, "AI model not found. Check GEMINI_MODEL.");
            return;
        }

        String prompt = PromptBuilder.build(subjectName, difficulty, count);
        int maxOutputTokens = Math.min(4096, Math.max(1024, count * 300));
        int minValid = count <= 3 ? count : Math.min(count, 3);

        AppDatabase.databaseWriteExecutor.execute(() -> {
            String lastError = "Could not generate questions. Please try again.";
            for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {
                if (attempt > 0) {
                    try {
                        Thread.sleep(BASE_BACKOFF_MS * attempt);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }

                Call<GeminiResponse> call = apiService.generateContent(
                        model, apiKey, new GeminiRequest(prompt, maxOutputTokens, model));
                activeCalls.add(call);
                try {
                    Response<GeminiResponse> response = call.execute();
                    if (call.isCanceled()) {
                        return;
                    }

                    if (!response.isSuccessful()) {
                        int code = response.code();
                        lastError = mapHttpError(code);
                        if (code == 503 && attempt < MAX_RETRIES) {
                            continue;
                        }
                        postError(callback, lastError);
                        return;
                    }

                    GeminiResponse body = response.body();
                    String rawText = body != null ? body.extractFirstText() : null;
                    List<Question> parsed = AiResponseParser.parse(
                            rawText, subjectId, minValid, random);
                    postSuccess(callback, parsed);
                    return;
                } catch (AiResponseParser.ParseException e) {
                    lastError = "Received an invalid response from AI. Please try again.";
                } catch (SocketTimeoutException e) {
                    lastError = "Server took too long to respond (timeout). Please retry.";
                } catch (UnknownHostException | ConnectException e) {
                    lastError = "No internet connection. Please check your network and retry.";
                } catch (IOException e) {
                    if (call.isCanceled()) {
                        return;
                    }
                    lastError = "Network error while contacting AI service.";
                } catch (Exception e) {
                    postError(callback, "Unexpected error while generating questions.");
                    return;
                } finally {
                    activeCalls.remove(call);
                }
            }
            postError(callback, lastError);
        });
    }

    @Override
    public void cancelAll() {
        for (Call<GeminiResponse> call : activeCalls) {
            call.cancel();
        }
        activeCalls.clear();
    }

    private static String mapHttpError(int statusCode) {
        if (statusCode == 401 || statusCode == 403) {
            return "Invalid or missing AI API key.";
        }
        if (statusCode == 404) {
            return "AI model not found. Check GEMINI_MODEL.";
        }
        if (statusCode == 429) {
            return "AI rate limit reached. Please wait a moment and try again.";
        }
        if (statusCode >= 500) {
            return "AI server error. Please try again later.";
        }
        return "AI request failed (HTTP " + statusCode + ").";
    }

    private void postSuccess(Callback callback, List<Question> questions) {
        mainHandler.post(() -> callback.onSuccess(questions));
    }

    private void postError(Callback callback, String message) {
        mainHandler.post(() -> callback.onError(message));
    }
}

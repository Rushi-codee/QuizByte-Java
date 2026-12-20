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
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class AiQuestionSource implements QuestionSource {

    private static final String BASE_URL = "https://generativelanguage.googleapis.com/";
    private static final int MAX_ATTEMPTS = 2;

    private final GeminiApiService apiService;
    private final Handler mainHandler;
    private final Random random;

    public AiQuestionSource() {
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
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

        AppDatabase.databaseWriteExecutor.execute(() -> {
            String lastError = "Could not generate questions. Please try again.";
            for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
                try {
                    Response<GeminiResponse> response = apiService
                            .generateContent(model, apiKey, new GeminiRequest(prompt))
                            .execute();

                    if (!response.isSuccessful()) {
                        postError(callback, mapHttpError(response.code()));
                        return;
                    }

                    GeminiResponse body = response.body();
                    String rawText = body != null ? body.extractFirstText() : null;
                    List<Question> parsed = AiResponseParser.parse(rawText, subjectId, random);
                    postSuccess(callback, parsed);
                    return;
                } catch (AiResponseParser.ParseException e) {
                    lastError = "Received an invalid response from AI. Please try again.";
                } catch (SocketTimeoutException e) {
                    postError(callback, "Request timed out. Please check your connection and retry.");
                    return;
                } catch (UnknownHostException | ConnectException e) {
                    postError(callback, "No internet connection. Please connect and retry.");
                    return;
                } catch (IOException e) {
                    postError(callback, "Network error while contacting AI service.");
                    return;
                } catch (Exception e) {
                    postError(callback, "Unexpected error while generating questions.");
                    return;
                }
            }
            postError(callback, lastError);
        });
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

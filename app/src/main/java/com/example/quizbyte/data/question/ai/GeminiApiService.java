package com.example.quizbyte.data.question.ai;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface GeminiApiService {

    @POST("v1beta/models/{model}:generateContent")
    Call<GeminiResponse> generateContent(
            @Path(value = "model", encoded = true) String model,
            @Header("x-goog-api-key") String apiKey,
            @Body GeminiRequest request
    );
}

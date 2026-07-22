package com.gepp.bumpia.api;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;

public interface ApiService {

    @Multipart
    @POST("potholes")
    Call<Void> uploadPothole(

            @Part MultipartBody.Part image,

            @Part("latitude") RequestBody latitude,

            @Part("longitude") RequestBody longitude,

            @Part("timestamp") RequestBody timestamp,

            @Part("confidence") RequestBody confidence
    );
}
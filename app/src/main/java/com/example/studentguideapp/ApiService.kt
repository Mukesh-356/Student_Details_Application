package com.example.studentguideapp

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

import okhttp3.MultipartBody
import retrofit2.http.Multipart
import retrofit2.http.Part


interface ApiService {

    @Multipart
    @POST("/api/files/upload")
    suspend fun uploadFile(
        @Part file: MultipartBody.Part
    ): FileUploadResponse

    @GET("/api/files/latest")
    suspend fun getLatestFile(): FileItem?


    @POST("/api/students")
    suspend fun createStudent(
        @Body body: StudentRequest
    ): StudentResponse

    @GET("/api/students")
    suspend fun getStudents(): List<StudentItem>

    @POST("/api/admin/login")
    suspend fun adminLogin(
        @Body body: AdminLoginRequest
    ): AdminLoginResponse
}

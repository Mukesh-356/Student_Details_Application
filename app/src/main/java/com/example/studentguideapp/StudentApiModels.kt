package com.example.studentguideapp

data class StudentRequest(
    val name: String,
    val group: String,
    val college: String,
    val place: String?,
    val goal: String?
)

data class StudentResponse(
    val message: String,
    val student: StudentItem?
)

data class StudentItem(
    val _id: String?,
    val name: String?,
    val group: String?,
    val college: String?,
    val place: String?,
    val goal: String?
)


data class AdminLoginRequest(
    val username: String,
    val password: String
)

data class AdminLoginResponse(
    val success: Boolean,
    val message: String
)

data class FileItem(
    val _id: String?,
    val originalName: String?,
    val fileName: String?,
    val url: String?,
    val size: Long?
)

data class FileUploadResponse(
    val success: Boolean,
    val message: String,
    val file: FileItem?
)


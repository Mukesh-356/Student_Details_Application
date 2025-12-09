package com.example.studentguideapp

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

class AdminDashboardAct : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AdminDashboardScreen()
        }
    }
}

enum class AdminMode {
    MENU, STUDENTS, UPLOAD
}

@Composable
fun AdminDashboardScreen() {

    var mode by remember { mutableStateOf(AdminMode.MENU) }

    Surface(modifier = Modifier.fillMaxSize()) {
        when (mode) {
            AdminMode.MENU -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Admin Dashboard",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(32.dp))

                        Button(
                            onClick = { mode = AdminMode.STUDENTS },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text("View Students Data")
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = { mode = AdminMode.UPLOAD },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text("Upload File (Max 2MB)")
                        }
                    }
                }
            }

            AdminMode.STUDENTS -> {
                AdminStudentsScreen(onBack = { mode = AdminMode.MENU })
            }

            AdminMode.UPLOAD -> {
                AdminUploadFileScreen(onBack = { mode = AdminMode.MENU })
            }
        }
    }
}

@Composable
fun AdminStudentsScreen(onBack: () -> Unit) {

    var students by remember { mutableStateOf<List<StudentItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        scope.launch {
            try {
                isLoading = true
                error = null
                students = RetrofitClient.api.getStudents()
            } catch (e: Exception) {
                e.printStackTrace()
                error = e.message
            } finally {
                isLoading = false
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(onClick = onBack) {
                    Text("< Back")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Registered Students",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                }

                error != null -> {
                    Text(
                        text = "Error: $error",
                        color = MaterialTheme.colorScheme.error
                    )
                }

                students.isEmpty() -> {
                    Text(text = "No students yet")
                }

                else -> {
                    LazyColumn {
                        items(students) { stu ->
                            StudentCard(stu)
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminUploadFileScreen(onBack: () -> Unit) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedName by remember { mutableStateOf<String?>(null) }
    var isUploading by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedUri = uri
        selectedName = uri?.lastPathSegment
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(onClick = onBack) {
                    Text("< Back")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Upload File (Max 2MB)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Choose any file (PDF recommended). " +
                        "Max allowed size is 2 MB."
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { launcher.launch("*/*") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Select File")
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = selectedName ?: "No file selected",
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    val uri = selectedUri
                    if (uri == null) {
                        Toast.makeText(context, "Please select a file", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    scope.launch {
                        try {
                            isUploading = true

                            val bytes =
                                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                    ?: run {
                                        Toast.makeText(
                                            context,
                                            "Unable to read file",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        return@launch
                                    }

                            // client-side size check (2MB)
                            if (bytes.size > 2 * 1024 * 1024) {
                                Toast.makeText(
                                    context,
                                    "File too large. Max 2MB only.",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@launch
                            }

                            val requestBody = bytes.toRequestBody(
                                "application/octet-stream".toMediaTypeOrNull()
                            )

                            val part = MultipartBody.Part.createFormData(
                                "file",
                                selectedName ?: "file",
                                requestBody
                            )

                            val res = RetrofitClient.api.uploadFile(part)

                            Toast.makeText(
                                context,
                                res.message,
                                Toast.LENGTH_SHORT
                            ).show()

                        } catch (e: Exception) {
                            e.printStackTrace()
                            Toast.makeText(
                                context,
                                "Upload failed: ${e.message}",
                                Toast.LENGTH_SHORT
                            ).show()
                        } finally {
                            isUploading = false
                        }
                    }
                },
                enabled = !isUploading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(if (isUploading) "Uploading..." else "Upload")
            }
        }
    }
}

@Composable
fun StudentCard(stu: StudentItem) {
    Card(
        elevation = CardDefaults.cardElevation(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = stu.name ?: "-", fontWeight = FontWeight.Bold)
            Text(text = "Group: ${stu.group ?: "-"}")
            Text(text = "College: ${stu.college ?: "-"}")
            if (!stu.place.isNullOrBlank()) {
                Text(text = "Place: ${stu.place}")
            }
            if (!stu.goal.isNullOrBlank()) {
                Text(text = "Goal: ${stu.goal}")
            }
        }
    }
}

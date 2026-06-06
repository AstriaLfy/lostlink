package com.example.lostlink.ui.home

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lostlink.data.model.Bookmark
import com.example.lostlink.data.model.Comment
import com.example.lostlink.data.model.Profile
import com.example.lostlink.data.model.Report
import com.example.lostlink.data.supabase.SupabaseConfig
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID

sealed interface HomeUiState {
    object Loading : HomeUiState
    data class Success(val reports: List<Report>) : HomeUiState
    data class Error(val message: String) : HomeUiState
}

class HomeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Semua Barang")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _currentUserId = MutableStateFlow("")
    val currentUserId: StateFlow<String> = _currentUserId.asStateFlow()

    private val _currentUserProfile = MutableStateFlow<Profile?>(null)
    val currentUserProfile: StateFlow<Profile?> = _currentUserProfile.asStateFlow()

    private val _myReports = MutableStateFlow<List<Report>>(emptyList())
    val myReports: StateFlow<List<Report>> = _myReports.asStateFlow()

    private val _totalFound = MutableStateFlow(0)
    val totalFound: StateFlow<Int> = _totalFound.asStateFlow()

    private val _totalActive = MutableStateFlow(0)
    val totalActive: StateFlow<Int> = _totalActive.asStateFlow()

    private val _comments = MutableStateFlow<List<Comment>>(emptyList())
    val comments: StateFlow<List<Comment>> = _comments.asStateFlow()

    private val _isCommentsLoading = MutableStateFlow(false)
    val isCommentsLoading: StateFlow<Boolean> = _isCommentsLoading.asStateFlow()

    private val _bookmarkedReports = MutableStateFlow<List<Report>>(emptyList())
    val bookmarkedReports: StateFlow<List<Report>> = _bookmarkedReports.asStateFlow()

    private val _isBookmarked = MutableStateFlow(false)
    val isBookmarked: StateFlow<Boolean> = _isBookmarked.asStateFlow()


    private val allReportsList = MutableStateFlow<List<Report>>(emptyList())

    init {
        observeSessionStatus()
        fetchReports()
    }

    private fun observeSessionStatus() {
        viewModelScope.launch {
            try {
                SupabaseConfig.client.auth.sessionStatus.collect { status ->
                    when (status) {
                        is SessionStatus.Authenticated -> {
                            val uid = status.session.user?.id ?: ""
                            _currentUserId.value = uid
                            if (uid.isNotEmpty()) {
                                fetchProfileAndMyReports()
                                fetchBookmarkedReports()
                            }
                        }
                        is SessionStatus.NotAuthenticated, SessionStatus.Initializing -> {
                            _currentUserId.value = ""
                        }
                        else -> {
                            _currentUserId.value = ""
                        }
                    }
                }
            } catch (e: Exception) {
                _currentUserId.value = ""
            }
        }
    }

    fun fetchReports() {
        viewModelScope.launch {
            _uiState.value = HomeUiState.Loading
            try {
                val supabaseReports = SupabaseConfig.client.postgrest.from("reports")
                    .select(columns = Columns.raw("*, profiles(*)"))
                    .decodeList<Report>()

                val sortedSupabaseReports = supabaseReports.sortedByDescending { it.createdAt }

                allReportsList.value = sortedSupabaseReports
                applyFilters()
            } catch (e: Exception) {
                _uiState.value = HomeUiState.Error(e.localizedMessage ?: "Gagal mengambil data laporan dari Supabase")
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun fetchProfileAndMyReports() {
        val userId = _currentUserId.value
        if (userId.isEmpty() || userId == "mock-user-123") {

            _currentUserProfile.value = Profile(
                id = "mock-user-123",
                fullName = "testing",
                phone = "+62 812-3456-7890",
                faculty = "FAKULTAS TEKNIK",
                studentId = "202409822",
                avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?q=80&w=200"
            )
            val localUserReports = allReportsList.value.filter { it.userId == "mock-user-123" }
            _myReports.value = localUserReports
            _totalFound.value = 12
            _totalActive.value = localUserReports.size.coerceAtLeast(3)
            return
        }

        viewModelScope.launch {
            try {
                val profileList = SupabaseConfig.client.postgrest.from("profiles")
                    .select {
                        filter {
                            eq("id", userId)
                        }
                    }
                    .decodeList<Profile>()
                val profile = profileList.firstOrNull()

                _currentUserProfile.value = profile ?: Profile(
                    id = userId,
                    fullName = "testing",
                    phone = "+62 812-3456-7890",
                    faculty = "FAKULTAS TEKNIK",
                    studentId = "202409822"
                )

                val userReports = SupabaseConfig.client.postgrest.from("reports")
                    .select(columns = Columns.raw("*, profiles(*)")) {
                        filter {
                            eq("user_id", userId)
                        }
                    }
                    .decodeList<Report>()

                val sorted = userReports.sortedByDescending { it.createdAt }
                _myReports.value = sorted

                _totalFound.value = sorted.count { it.status == "found" }
                _totalActive.value = sorted.count { it.status == "lost" && !it.isResolved }
            } catch (e: Exception) {
                _currentUserProfile.value = Profile(
                    id = userId,
                    fullName = "Ahmad Sulaiman",
                    phone = "+62 812-3456-7890",
                    faculty = "FAKULTAS TEKNIK",
                    studentId = "202409822"
                )
                val localUserReports = allReportsList.value.filter { it.userId == userId }
                _myReports.value = localUserReports
                _totalFound.value = localUserReports.count { it.status == "found" }
                _totalActive.value = localUserReports.count { it.status == "lost" }
            }
        }
    }

    fun refreshReports() {
        _isRefreshing.value = true
        fetchReports()
    }

    fun search(query: String) {
        _searchQuery.value = query
        applyFilters()
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
        applyFilters()
    }

    private fun applyFilters() {
        val query = _searchQuery.value.trim().lowercase()
        val category = _selectedCategory.value

        val filtered = allReportsList.value.filter { report ->
            val matchesSearch = report.title.lowercase().contains(query) ||
                    report.location.lowercase().contains(query)

            val matchesCategory = category == "Semua Barang" ||
                    report.category.equals(category, ignoreCase = true)

            matchesSearch && matchesCategory
        }

        _uiState.value = HomeUiState.Success(filtered)
    }

    private fun uriToByteArray(context: Context, uri: Uri): ByteArray? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                inputStream.readBytes()
            }
        } catch (e: Exception) {
            null
        }
    }

    fun createReport(
        title: String,
        description: String,
        category: String,
        status: String,
        location: String,
        imageUri: Uri?,
        context: Context,
        onSuccess: () -> Unit
    ) {
        if (title.isBlank() || description.isBlank() || location.isBlank()) {
            _uiState.value = HomeUiState.Error("Semua bidang wajib diisi!")
            return
        }

        _uiState.value = HomeUiState.Loading
        viewModelScope.launch {
            try {
                val userId = _currentUserId.value
                if (userId.isEmpty() || userId == "mock-user-123") {
                    _uiState.value = HomeUiState.Error("Anda harus login terlebih dahulu!")
                    return@launch
                }
                var uploadedImageUrl: String? = null

                if (imageUri != null) {
                    val bytes = uriToByteArray(context, imageUri)
                    if (bytes != null) {
                        val fileName = "${System.currentTimeMillis()}_photo.jpg"
                        val storagePath = "$userId/$fileName"

                        val bucket = SupabaseConfig.client.storage.from("report-images")
                        bucket.upload(storagePath, bytes)
                        uploadedImageUrl = bucket.publicUrl(storagePath)
                    }
                }

                val insertBody = buildJsonObject {
                    put("user_id", userId)
                    put("title", title)
                    put("description", description)
                    put("category", category)
                    put("status", status)
                    put("location", location)
                    if (uploadedImageUrl != null) {
                        put("image_url", uploadedImageUrl)
                    }
                    put("is_resolved", false)
                }

                SupabaseConfig.client.postgrest.from("reports").insert(insertBody)

                fetchReports()
                onSuccess()
            } catch (e: Exception) {
                _uiState.value = HomeUiState.Error(e.localizedMessage ?: "Gagal membuat laporan")
            }
        }
    }

    fun updateReport(
        reportId: String,
        title: String,
        description: String,
        category: String,
        status: String,
        location: String,
        newImageUri: Uri?,
        oldImageUrl: String?,
        context: Context,
        onSuccess: () -> Unit
    ) {
        if (title.isBlank() || description.isBlank() || location.isBlank()) {
            _uiState.value = HomeUiState.Error("Semua bidang wajib diisi!")
            return
        }

        _uiState.value = HomeUiState.Loading
        viewModelScope.launch {
            try {
                val userId = _currentUserId.value
                if (userId.isEmpty() || userId == "mock-user-123") {
                    _uiState.value = HomeUiState.Error("Anda harus login terlebih dahulu!")
                    return@launch
                }
                var finalImageUrl: String? = oldImageUrl

                if (newImageUri != null) {
                    val bytes = uriToByteArray(context, newImageUri)
                    if (bytes != null) {
                        val fileName = "${System.currentTimeMillis()}_photo.jpg"
                        val storagePath = "$userId/$fileName"

                        val bucket = SupabaseConfig.client.storage.from("report-images")
                        bucket.upload(storagePath, bytes)
                        finalImageUrl = bucket.publicUrl(storagePath)
                    }
                }

                val updateBody = buildJsonObject {
                    put("title", title)
                    put("description", description)
                    put("category", category)
                    put("status", status)
                    put("location", location)
                    if (finalImageUrl != null) {
                        put("image_url", finalImageUrl)
                    }
                }

                SupabaseConfig.client.postgrest.from("reports").update(updateBody) {
                    filter {
                        eq("id", reportId)
                    }
                }

                fetchReports()
                onSuccess()
            } catch (e: Exception) {
                _uiState.value = HomeUiState.Error(e.localizedMessage ?: "Gagal memperbarui laporan")
            }
        }
    }

    fun deleteReport(reportId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = HomeUiState.Loading
            try {

                SupabaseConfig.client.postgrest.from("reports")
                    .delete {
                        filter {
                            eq("id", reportId)
                        }
                    }
                fetchReports()
                onSuccess()
            } catch (e: Exception) {
                _uiState.value = HomeUiState.Error(e.localizedMessage ?: "Gagal menghapus laporan")
            }
        }
    }

    fun getReportById(reportId: String): Report? {
        return allReportsList.value.find { it.id == reportId }
    }

    fun updateProfile(
        fullName: String,
        phone: String,
        faculty: String,
        studentId: String,
        newAvatarUri: Uri?,
        oldAvatarUrl: String?,
        context: Context,
        onSuccess: () -> Unit
    ) {
        if (fullName.isBlank()) {
            _uiState.value = HomeUiState.Error("Nama lengkap tidak boleh kosong!")
            return
        }

        _uiState.value = HomeUiState.Loading
        viewModelScope.launch {
            try {
                val userId = _currentUserId.value
                if (userId.isEmpty() || userId == "mock-user-123") {
                    _currentUserProfile.value = Profile(
                        id = "mock-user-123",
                        fullName = fullName,
                        phone = phone.ifBlank { null },
                        faculty = faculty.ifBlank { null },
                        studentId = studentId.ifBlank { null },
                        avatarUrl = newAvatarUri?.toString() ?: oldAvatarUrl
                    )
                    applyFilters()
                    onSuccess()
                    return@launch
                }

                var finalAvatarUrl: String? = oldAvatarUrl

                if (newAvatarUri != null) {
                    val bytes = uriToByteArray(context, newAvatarUri)
                    if (bytes != null) {
                        val fileName = "avatar_${System.currentTimeMillis()}.jpg"
                        val storagePath = "$userId/$fileName"

                        val bucket = SupabaseConfig.client.storage.from("report-images")
                        bucket.upload(storagePath, bytes)
                        finalAvatarUrl = bucket.publicUrl(storagePath)
                    }
                }

                val updateBody = buildJsonObject {
                    put("id", userId)
                    put("full_name", fullName)
                    put("phone", phone)
                    put("faculty", faculty)
                    put("student_id", studentId)
                    if (finalAvatarUrl != null) {
                        put("avatar_url", finalAvatarUrl)
                    }
                }

                SupabaseConfig.client.postgrest.from("profiles").upsert(updateBody)

                fetchProfileAndMyReports()
                applyFilters()
                onSuccess()
            } catch (e: Exception) {
                _uiState.value = HomeUiState.Error(e.localizedMessage ?: "Gagal memperbarui profil")
            }
        }
    }

    fun fetchComments(reportId: String) {
        viewModelScope.launch {
            _isCommentsLoading.value = true
            try {
                val list = SupabaseConfig.client.postgrest.from("comments")
                    .select(columns = Columns.raw("*, profiles(*)")) {
                        filter {
                            eq("report_id", reportId)
                        }
                    }
                    .decodeList<Comment>()
                _comments.value = list.sortedBy { it.createdAt }
            } catch (e: Exception) {
                _comments.value = emptyList()
            } finally {
                _isCommentsLoading.value = false
            }
        }
    }

    fun postComment(reportId: String, content: String, onSuccess: () -> Unit) {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            try {
                val userId = _currentUserId.value
                if (userId.isEmpty() || userId == "mock-user-123") {
                    val mockComment = Comment(
                        id = UUID.randomUUID().toString(),
                        reportId = reportId,
                        userId = "mock-user-123",
                        content = trimmed,
                        createdAt = "2026-06-06T12:00:00Z",
                        profiles = _currentUserProfile.value ?: Profile(
                            id = "mock-user-123",
                            fullName = "testing",
                            phone = "+62 812-3456-7890",
                            faculty = "FAKULTAS TEKNIK",
                            studentId = "202409822"
                        )
                    )
                    _comments.value = _comments.value + mockComment
                    onSuccess()
                    return@launch
                }

                val insertBody = buildJsonObject {
                    put("report_id", reportId)
                    put("user_id", userId)
                    put("content", trimmed)
                }

                SupabaseConfig.client.postgrest.from("comments").insert(insertBody)
                fetchComments(reportId)
                onSuccess()
            } catch (e: Exception) {
            }
        }
    }

    fun deleteComment(commentId: String, reportId: String) {
        viewModelScope.launch {
            try {
                val userId = _currentUserId.value
                if (userId.isEmpty() || userId == "mock-user-123") {
                    _comments.value = _comments.value.filterNot { it.id == commentId }
                    return@launch
                }

                SupabaseConfig.client.postgrest.from("comments")
                    .delete {
                        filter {
                            eq("id", commentId)
                        }
                    }
                fetchComments(reportId)
            } catch (e: Exception) {

            }
        }
    }

    fun fetchBookmarkedReports() {
        val userId = _currentUserId.value
        if (userId.isEmpty() || userId == "mock-user-123") {
            val mockBookmarks = allReportsList.value.take(1)
            _bookmarkedReports.value = mockBookmarks
            return
        }
        viewModelScope.launch {
            try {
                val bookmarkList = SupabaseConfig.client.postgrest.from("bookmarks")
                    .select(columns = Columns.raw("*, reports(*, profiles(*))")) {
                        filter {
                            eq("user_id", userId)
                        }
                    }
                    .decodeList<Bookmark>()
                val list = bookmarkList.mapNotNull { it.reports }
                _bookmarkedReports.value = list.sortedByDescending { it.createdAt }
            } catch (e: Exception) {
                _bookmarkedReports.value = emptyList()
            }
        }
    }

    fun checkIfBookmarked(reportId: String) {
        val userId = _currentUserId.value
        if (userId.isEmpty() || userId == "mock-user-123") {
            return
        }
        viewModelScope.launch {
            try {
                val exists = SupabaseConfig.client.postgrest.from("bookmarks")
                    .select {
                        filter {
                            eq("user_id", userId)
                            eq("report_id", reportId)
                        }
                    }
                    .decodeList<Bookmark>()
                _isBookmarked.value = exists.isNotEmpty()
            } catch (e: Exception) {
                _isBookmarked.value = false
            }
        }
    }

    fun toggleBookmark(reportId: String) {
        val userId = _currentUserId.value
        if (userId.isEmpty() || userId == "mock-user-123") {
            _isBookmarked.value = !_isBookmarked.value
            if (_isBookmarked.value) {
                val report = allReportsList.value.find { it.id == reportId }
                if (report != null) {
                    _bookmarkedReports.value = _bookmarkedReports.value + report
                }
            } else {
                _bookmarkedReports.value = _bookmarkedReports.value.filterNot { it.id == reportId }
            }
            return
        }
        viewModelScope.launch {
            try {
                if (_isBookmarked.value) {
                    SupabaseConfig.client.postgrest.from("bookmarks")
                        .delete {
                            filter {
                                eq("user_id", userId)
                                eq("report_id", reportId)
                            }
                        }
                    _isBookmarked.value = false
                } else {
                    val insertBody = buildJsonObject {
                        put("user_id", userId)
                        put("report_id", reportId)
                    }
                    SupabaseConfig.client.postgrest.from("bookmarks").insert(insertBody)
                    _isBookmarked.value = true
                }
                fetchBookmarkedReports()
            } catch (e: Exception) {
            }
        }
    }
}
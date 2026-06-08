package com.example.regina_app

import android.content.Context
import com.example.regina_app.data.local.database.AppDatabase
import com.example.regina_app.data.local.datastore.SettingsDataStore
import com.example.regina_app.domain.repository.CollectionRepository
import com.example.regina_app.domain.repository.MoodRepository
import com.example.regina_app.domain.repository.ThoughtRepository
import com.example.regina_app.domain.repository.DainsleifRepository
import com.example.regina_app.presentation.settings.SettingsViewModel
import com.example.regina_app.util.ImageStorage
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.MutableStateFlow
import com.example.regina_app.domain.repository.LocalModelStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.*
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class SettingsViewModelTest {

    private lateinit var viewModel: SettingsViewModel
    private val settingsDataStore = mock(SettingsDataStore::class.java)
    private val thoughtRepository = mock(ThoughtRepository::class.java)
    private val collectionRepository = mock(CollectionRepository::class.java)
    private val moodRepository = mock(MoodRepository::class.java)
    private val imageStorage = mock(ImageStorage::class.java)
    private val db = mock(AppDatabase::class.java)
    private val dainsleifRepository = mock(DainsleifRepository::class.java)
    private val context = mock(Context::class.java)

    @Before
    fun setUp() {
        `when`(settingsDataStore.darkThemeFlow).thenReturn(flowOf(true))
        `when`(settingsDataStore.biometricLockFlow).thenReturn(flowOf(false))
        `when`(settingsDataStore.geminiApiKeyFlow).thenReturn(flowOf(""))
        `when`(dainsleifRepository.localModelStatus).thenReturn(MutableStateFlow(LocalModelStatus.Idle))
        
        viewModel = SettingsViewModel(
            settingsDataStore = settingsDataStore,
            thoughtRepository = thoughtRepository,
            collectionRepository = collectionRepository,
            moodRepository = moodRepository,
            imageStorage = imageStorage,
            db = db,
            dainsleifRepository = dainsleifRepository,
            context = context
        )
    }

    @Test
    fun testRestoreAllDataSynchronousResilience() = runBlocking {
        // Prepare valid mock ZIP archive content in-memory
        val byteStream = ByteArrayOutputStream()
        ZipOutputStream(byteStream).use { zos ->
            val entry = ZipEntry("database/regina_database")
            zos.putNextEntry(entry)
            zos.write("mock db content".toByteArray())
            zos.closeEntry()
        }
        val inputStream = ByteArrayInputStream(byteStream.toByteArray())

        // Setup mock files and paths
        val mockDbFile = File.createTempFile("mock_regina_database", "")
        mockDbFile.deleteOnExit()
        `when`(context.getDatabasePath("regina_database")).thenReturn(mockDbFile)

        val mockFilesDir = File.createTempFile("mock_files_dir", "")
        mockFilesDir.delete()
        mockFilesDir.mkdirs()
        mockFilesDir.deleteOnExit()
        `when`(context.filesDir).thenReturn(mockFilesDir)

        // Invoke the suspend restoreAllData method directly inside runBlocking
        var success = false
        try {
            viewModel.restoreAllData(inputStream)
            success = true
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Verify that the operation succeeded without throwing CancellationException
        assertTrue(success)
        verify(db).close()
    }
}

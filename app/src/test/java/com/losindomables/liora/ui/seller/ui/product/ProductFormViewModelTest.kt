package com.losindomables.liora.ui.seller.ui.product

import android.net.fakeTestUri
import com.losindomables.liora.data.remote.error.FieldErrorDto
import com.losindomables.liora.domain.error.AppError
import com.losindomables.liora.seller.domain.MediaFileInfo
import com.losindomables.liora.seller.domain.MediaFolder
import com.losindomables.liora.seller.domain.UploadedMedia
import com.losindomables.liora.ui.seller.FakeSellerRepository
import com.losindomables.liora.ui.seller.domain.model.FieldError
import com.losindomables.liora.ui.seller.domain.model.ProductField
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProductFormViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var repo: FakeSellerRepository
    private lateinit var viewModel: ProductFormViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repo = FakeSellerRepository()
        viewModel = ProductFormViewModel(repo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun fillValidForm() {
        viewModel.onNameChange("Vestido")
        viewModel.onDescriptionChange("Un vestido bonito")
        viewModel.onPriceChange("850.00")
        viewModel.onStockChange("10")
        viewModel.onImagePicked(fakeTestUri())
    }

    @Test
    fun `onSubmit with empty fields publishes errors and does not call the repository`() = runTest(dispatcher) {
        viewModel.onSubmit()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(FieldError.REQUIRED, state.errors[ProductField.NAME])
        assertEquals(FieldError.REQUIRED, state.errors[ProductField.DESCRIPTION])
        assertEquals(FieldError.REQUIRED, state.errors[ProductField.PRICE])
        assertEquals(FieldError.REQUIRED, state.errors[ProductField.STOCK])
        assertEquals(FieldError.REQUIRED, state.errors[ProductField.IMAGE])
        assertFalse(state.isSubmitting)
        assertEquals(0, repo.uploadCalls)
    }

    @Test
    fun `editing a field clears only its error`() = runTest(dispatcher) {
        viewModel.onSubmit()

        viewModel.onNameChange("Vestido")

        val state = viewModel.state.value
        assertNull(state.errors[ProductField.NAME])
        assertEquals(FieldError.REQUIRED, state.errors[ProductField.DESCRIPTION])
        assertEquals(FieldError.REQUIRED, state.errors[ProductField.PRICE])
    }

    @Test
    fun `onSizeToggle adds and removes sizes`() {
        viewModel.onSizeToggle("S")
        viewModel.onSizeToggle("M")
        assertEquals(setOf("S", "M"), viewModel.state.value.sizes)

        viewModel.onSizeToggle("S")
        assertEquals(setOf("M"), viewModel.state.value.sizes)
    }

    @Test
    fun `picking an oversized image is rejected before uploading`() = runTest(dispatcher) {
        repo.inspectResult = Result.success(MediaFileInfo("big.jpg", "image/jpeg", 6L * 1024 * 1024))

        viewModel.onImagePicked(fakeTestUri())
        advanceUntilIdle()

        val state = viewModel.state.value
        assertNull(state.imageUri)
        assertEquals(FieldError.FILE_TOO_LARGE, state.errors[ProductField.IMAGE])
    }

    @Test
    fun `picking an unsupported format is rejected`() = runTest(dispatcher) {
        repo.inspectResult = Result.success(MediaFileInfo("a.gif", "image/gif", 1000L))

        viewModel.onImagePicked(fakeTestUri())
        advanceUntilIdle()

        assertEquals(FieldError.UNSUPPORTED_FORMAT, viewModel.state.value.errors[ProductField.IMAGE])
    }

    @Test
    fun `successful submit uploads to products folder, creates product and resets the form`() = runTest(dispatcher) {
        fillValidForm()
        advanceUntilIdle()
        viewModel.onSizeToggle("S")
        viewModel.onSizeToggle("M")

        viewModel.onSubmit()
        advanceUntilIdle()

        assertEquals(MediaFolder.PRODUCTS, repo.lastFolder)
        assertEquals("liora/1/products/abc", repo.lastProduct?.imagePublicId)
        assertEquals("S,M", repo.lastProduct?.size)
        val state = viewModel.state.value
        assertTrue(state.isSaved)
        assertFalse(state.isSubmitting)
        assertEquals("", state.name)
        assertNull(state.imageUri)
    }

    @Test
    fun `submit is ignored while another submit is in progress`() = runTest(dispatcher) {
        fillValidForm()
        advanceUntilIdle()
        repo.uploadGate = CompletableDeferred()

        viewModel.onSubmit()
        advanceUntilIdle()
        assertTrue(viewModel.state.value.isSubmitting)
        assertEquals(0.5f, viewModel.state.value.uploadProgress)

        viewModel.onSubmit()
        advanceUntilIdle()

        assertEquals(1, repo.uploadCalls)
    }

    @Test
    fun `cancel stops the submit and keeps the form editable`() = runTest(dispatcher) {
        fillValidForm()
        advanceUntilIdle()
        repo.uploadGate = CompletableDeferred()

        viewModel.onSubmit()
        advanceUntilIdle()
        viewModel.onCancelSubmit()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertFalse(state.isSubmitting)
        assertEquals(0, repo.createCalls)
        assertEquals("Vestido", state.name)
        assertNotNull(state.imageUri)
    }

    @Test
    fun `backend 400 field errors are mapped to their fields`() = runTest(dispatcher) {
        fillValidForm()
        advanceUntilIdle()
        repo.createResult = Result.failure(
            AppError.Validation(listOf(FieldErrorDto("price", "El precio debe ser mayor a 0")))
        )

        viewModel.onSubmit()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals("El precio debe ser mayor a 0", state.serverErrors[ProductField.PRICE])
        assertNull(state.submitError)
        assertFalse(state.isSaved)
    }

    @Test
    fun `backend 403 is exposed as a general error`() = runTest(dispatcher) {
        fillValidForm()
        advanceUntilIdle()
        repo.uploadResult = Result.failure(AppError.Forbidden)

        viewModel.onSubmit()
        advanceUntilIdle()

        assertEquals(AppError.Forbidden, viewModel.state.value.submitError)
        assertFalse(viewModel.state.value.isSubmitting)
    }

    @Test
    fun `payload too large is shown on the image field`() = runTest(dispatcher) {
        fillValidForm()
        advanceUntilIdle()
        repo.uploadResult = Result.failure(AppError.PayloadTooLarge())

        viewModel.onSubmit()
        advanceUntilIdle()

        assertEquals(FieldError.FILE_TOO_LARGE, viewModel.state.value.errors[ProductField.IMAGE])
    }

    @Test
    fun `retry after a failed create reuses the uploaded image instead of uploading again`() = runTest(dispatcher) {
        fillValidForm()
        advanceUntilIdle()
        repo.createResult = Result.failure(AppError.Server(500))

        viewModel.onSubmit()
        advanceUntilIdle()
        assertEquals(UploadedMedia("liora/1/products/abc"), viewModel.state.value.uploadedImage)

        repo.createResult = Result.success(7L)
        viewModel.onSubmit()
        advanceUntilIdle()

        assertEquals(1, repo.uploadCalls)
        assertEquals(2, repo.createCalls)
        assertTrue(viewModel.state.value.isSaved)
    }
}

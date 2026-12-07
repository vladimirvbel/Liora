package com.losindomables.liora.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.losindomables.liora.R
import com.losindomables.liora.cart.data.CartRepository
import com.losindomables.liora.cart.domain.CartItemType
import com.losindomables.liora.catalog.data.ProductRepository
import com.losindomables.liora.catalog.domain.Product
import com.losindomables.liora.courses.data.CourseRepository
import com.losindomables.liora.ui.cart.CartMessage
import com.losindomables.liora.ui.cart.toCartMessageRes
import com.losindomables.liora.ui.common.UiState
import com.losindomables.liora.ui.common.toCatalogModelError
import com.losindomables.liora.ui.courses.CourseUi
import com.losindomables.liora.ui.courses.toCourseAppError
import com.losindomables.liora.ui.courses.toUi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlin.math.max

/** Una diapositiva del carrusel: una prenda o un curso reales, nunca texto de relleno. */
data class HeroSlide(
    val key: String,
    val isCourse: Boolean,
    val targetId: String,
    val title: String,
    val subtitle: String,
    val imageUrl: String?
)

data class HomeUiState(
    val products: UiState<List<Product>> = UiState.Loading,
    val courses: UiState<List<CourseUi>> = UiState.Loading,
    val cartCount: Int = 0,
    val isRefreshing: Boolean = false,
    /** Prenda que se está agregando al carrito, para deshabilitar su botón "+". */
    val addingProductId: Long? = null
) {
    val isLoading: Boolean
        get() = products is UiState.Loading && courses is UiState.Loading

    /** Ninguna de las dos secciones pudo cargar: se muestra el error a pantalla completa. */
    val allFailed: Boolean
        get() = products is UiState.Error && courses is UiState.Error

    val isEmpty: Boolean
        get() = (products as? UiState.Success)?.data?.isEmpty() == true &&
            (courses as? UiState.Success)?.data?.isEmpty() == true

    /** Prendas y cursos intercalados (p0, c0, p1, c1, p2) para que el carrusel mezcle ambos. */
    val slides: List<HeroSlide>
        get() {
            val garments = (products as? UiState.Success)?.data.orEmpty().take(MAX_PRODUCT_SLIDES)
            val lessons = (courses as? UiState.Success)?.data.orEmpty().take(MAX_COURSE_SLIDES)
            return buildList {
                for (i in 0 until max(garments.size, lessons.size)) {
                    garments.getOrNull(i)?.let { add(it.toSlide()) }
                    lessons.getOrNull(i)?.let { add(it.toSlide()) }
                }
            }
        }

    private fun Product.toSlide() = HeroSlide(
        key = "product-$id",
        isCourse = false,
        targetId = id.toString(),
        title = name,
        subtitle = description,
        imageUrl = coverUrl
    )

    private fun CourseUi.toSlide() = HeroSlide(
        key = "course-$id",
        isCourse = true,
        targetId = id,
        title = title,
        subtitle = description,
        imageUrl = thumbnailUrl
    )

    companion object {
        const val MAX_PRODUCT_SLIDES = 3
        const val MAX_COURSE_SLIDES = 2
    }
}

/**
 * Inicio del cliente. Prendas, cursos y contador del carrito se piden por separado: si una
 * sección falla, las demás se muestran igual.
 */
class HomeViewModel(
    private val productRepository: ProductRepository,
    private val courseRepository: CourseRepository,
    private val cartRepository: CartRepository
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private val _message = MutableStateFlow<CartMessage?>(null)
    val message: StateFlow<CartMessage?> = _message.asStateFlow()

    private var loadJob: Job? = null
    private var messageCounter = 0L

    init {
        load(isRefresh = false)
    }

    fun retry() = load(isRefresh = false)

    fun refresh() {
        _state.update { it.copy(isRefreshing = true) }
        load(isRefresh = true)
        refreshCartCount()
    }

    private fun load(isRefresh: Boolean) {
        loadJob?.cancel()
        if (!isRefresh) {
            _state.update { it.copy(products = UiState.Loading, courses = UiState.Loading) }
        }
        loadJob = viewModelScope.launch {
            val jobs = listOf(
                launch {
                    productRepository.getProducts(page = 0, size = PAGE_SIZE)
                        .onSuccess { page ->
                            _state.update { it.copy(products = UiState.Success(page.items)) }
                        }
                        .onFailure { error ->
                            _state.update { it.copy(products = UiState.Error(error.toCatalogModelError())) }
                        }
                },
                launch {
                    courseRepository.getPublishedCourses(page = 0, size = PAGE_SIZE)
                        .onSuccess { page ->
                            _state.update {
                                it.copy(courses = UiState.Success(page.items.map { course -> course.toUi() }))
                            }
                        }
                        .onFailure { error ->
                            _state.update { it.copy(courses = UiState.Error(error.toCourseAppError())) }
                        }
                }
            )
            jobs.joinAll()
            _state.update { it.copy(isRefreshing = false) }
        }
    }

    /** El contador es secundario: si falla se deja el último valor, sin molestar al usuario. */
    fun refreshCartCount() {
        viewModelScope.launch {
            cartRepository.getCart().onSuccess { cart ->
                _state.update { it.copy(cartCount = cart.unitsCount) }
            }
        }
    }

    /**
     * Agrega una prenda sin talla. Las que tienen tallas deben elegirla en su detalle, así que
     * la pantalla no llama aquí en ese caso.
     */
    fun addProduct(product: Product) {
        if (_state.value.addingProductId != null) return
        _state.update { it.copy(addingProductId = product.id) }
        viewModelScope.launch {
            cartRepository.addItem(CartItemType.PRODUCT, product.id, size = null, quantity = 1)
                .onSuccess { cart ->
                    _state.update { it.copy(cartCount = cart.unitsCount) }
                    emit(R.string.cart_added)
                }
                .onFailure { emit(it.toCartMessageRes()) }
            _state.update { it.copy(addingProductId = null) }
        }
    }

    fun showComingSoon() = emit(R.string.home_coming_soon)

    fun onMessageShown() {
        _message.value = null
    }

    private fun emit(textRes: Int) {
        messageCounter += 1
        _message.value = CartMessage(messageCounter, textRes)
    }

    class Factory(
        private val productRepository: ProductRepository,
        private val courseRepository: CourseRepository,
        private val cartRepository: CartRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(HomeViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return HomeViewModel(productRepository, courseRepository, cartRepository) as T
        }
    }

    private companion object {
        const val PAGE_SIZE = 10
    }
}

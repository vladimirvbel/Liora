package android.net

import android.os.Parcel
import sun.misc.Unsafe

/**
 * Instancia stub de [Uri] para pruebas unitarias JVM sin depender de Mockito/Robolectric.
 */
private class StubTestUri : Uri() {
    override fun isHierarchical(): Boolean = true
    override fun isOpaque(): Boolean = false
    override fun isRelative(): Boolean = false
    override fun isAbsolute(): Boolean = true
    override fun getScheme(): String = "content"
    override fun getSchemeSpecificPart(): String = "//media/test"
    override fun getEncodedSchemeSpecificPart(): String = "//media/test"
    override fun getAuthority(): String = "media"
    override fun getEncodedAuthority(): String = "media"
    override fun getUserInfo(): String? = null
    override fun getEncodedUserInfo(): String? = null
    override fun getHost(): String = "media"
    override fun getPort(): Int = -1
    override fun getPath(): String = "/test"
    override fun getEncodedPath(): String = "/test"
    override fun getQuery(): String? = null
    override fun getEncodedQuery(): String? = null
    override fun getFragment(): String? = null
    override fun getEncodedFragment(): String? = null
    override fun getPathSegments(): MutableList<String> = mutableListOf("test")
    override fun getLastPathSegment(): String = "test"
    override fun buildUpon(): Builder = throw UnsupportedOperationException()
    override fun describeContents(): Int = 0
    override fun writeToParcel(dest: Parcel, flags: Int) = Unit
    override fun equals(other: Any?): Boolean = other === this
    override fun hashCode(): Int = System.identityHashCode(this)
    override fun compareTo(other: Uri): Int = if (other === this) 0 else -1
    override fun toString(): String = "content://media/test"
}

fun fakeTestUri(): Uri {
    val field = Unsafe::class.java.getDeclaredField("theUnsafe")
    field.isAccessible = true
    val unsafe = field.get(null) as Unsafe
    return unsafe.allocateInstance(StubTestUri::class.java) as Uri
}

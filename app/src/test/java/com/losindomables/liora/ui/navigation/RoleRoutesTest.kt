package com.losindomables.liora.ui.navigation

import com.losindomables.liora.domain.model.Role
import org.junit.Assert.assertEquals
import org.junit.Test

class RoleRoutesTest {
    @Test
    fun cadaRolTieneSuRuta() {
        assertEquals(AuthRoutes.CUSTOMER_HOME, Role.CLIENTE.homeRoute())
        assertEquals(AuthRoutes.SELLER_DASHBOARD, Role.VENDEDOR.homeRoute())
        assertEquals(AuthRoutes.ADMIN_DASHBOARD, Role.ADMIN.homeRoute())
    }

    @Test
    fun lasRutasSonDistintas() {
        assertEquals(Role.entries.size, Role.entries.map { it.homeRoute() }.toSet().size)
    }
}

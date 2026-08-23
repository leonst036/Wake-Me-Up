package tech.legaming.wakemeup.healthConnect

import androidx.health.connect.client.testing.FakeHealthConnectClient
import androidx.health.connect.client.testing.FakePermissionController
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RequestPermissionsTest {

    private lateinit var fakePermissionController: FakePermissionController
    private lateinit var fakeHealthConnectClient: FakeHealthConnectClient
    private lateinit var requestPermissions: RequestPermissions

    @Before
    fun setup() {
        fakePermissionController = FakePermissionController(grantAll = false)
        fakeHealthConnectClient = FakeHealthConnectClient(permissionController = fakePermissionController)
        requestPermissions = RequestPermissions(fakeHealthConnectClient)
    }

    @Test
    fun `hasAllPermissions returns false when no permissions are granted`() = runTest {
        // When
        val result = requestPermissions.hasAllPermissions()
        
        // Then
        assertFalse(result)
    }

    @Test
    fun `hasAllPermissions returns true when all required permissions are granted`() = runTest {
        // Given
        fakePermissionController.grantPermissions(requestPermissions.permissions)
        
        // When
        val result = requestPermissions.hasAllPermissions()
        
        // Then
        assertTrue(result)
    }
}

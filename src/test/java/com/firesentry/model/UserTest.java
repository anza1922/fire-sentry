package com.firesentry.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    @Test
    void testAdminHasAllPermissions() {
        User admin = new User(1, "admin", "Admin", "ADMIN", "AKTIF");
        for (Permission p : Permission.values()) {
            assertTrue(admin.can(p), "Admin harus bisa: " + p);
        }
    }

    @Test
    void testPetugasHasLimitedPermissions() {
        User petugas = new User(2, "petugas", "Petugas", "PETUGAS", "AKTIF");
        assertTrue(petugas.can(Permission.ADD_REPORT));
        assertTrue(petugas.can(Permission.VIEW_DASHBOARD));
        assertTrue(petugas.can(Permission.VIEW_RISK_ANALYSIS));
        assertFalse(petugas.can(Permission.MANAGE_USERS));
        assertFalse(petugas.can(Permission.DELETE_REPORT));
        assertFalse(petugas.can(Permission.VIEW_AUDIT_LOG));
        assertFalse(petugas.can(Permission.EXPORT_DATA));
        assertFalse(petugas.can(Permission.BACKUP_DATABASE));
    }

    @Test
    void testIsAdmin() {
        assertTrue(new User(1, "admin", "Admin", "ADMIN", "AKTIF").isAdmin());
        assertFalse(new User(2, "petugas", "Petugas", "PETUGAS", "AKTIF").isAdmin());
    }

    @Test
    void testIsPetugas() {
        assertTrue(new User(2, "petugas", "Petugas", "PETUGAS", "AKTIF").isPetugas());
        assertFalse(new User(1, "admin", "Admin", "ADMIN", "AKTIF").isPetugas());
    }

    @Test
    void testToString() {
        User user = new User(1, "admin", "Administrator", "ADMIN", "AKTIF");
        assertEquals("Administrator (ADMIN)", user.toString());
    }
}

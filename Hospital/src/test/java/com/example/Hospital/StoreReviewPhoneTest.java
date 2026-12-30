package com.example.Hospital;

import com.example.Hospital.Service.OtpAuthenticationService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StoreReviewPhoneTest {

    @Test
    void normalizeIndianMobileToE164() {
        assertEquals("+919876543210", OtpAuthenticationService.normalizePhone("9876543210"));
        assertEquals("+919876543210", OtpAuthenticationService.normalizePhone("+919876543210"));
    }

    @Test
    void storeReviewPhonesMatchAcrossFormats() {
        String a = OtpAuthenticationService.normalizePhone("+919876543210");
        String b = OtpAuthenticationService.normalizePhone("9876543210");
        assertTrue(a.equals(b));
        assertFalse(a.equals(OtpAuthenticationService.normalizePhone("+919876543211")));
    }
}
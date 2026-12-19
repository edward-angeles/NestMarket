package com.example.nestmarket.utils;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ProfileInitialsTest {

    @Test
    public void twoWordNameUsesFirstAndLastInitials() {
        assertEquals("JD", ProfileInitials.fromName("Jane Doe"));
    }

    @Test
    public void singleWordNameUsesFirstLetter() {
        assertEquals("J", ProfileInitials.fromName("Jane"));
    }

    @Test
    public void threeWordNameUsesFirstAndLastInitials() {
        assertEquals("JD", ProfileInitials.fromName("Jane Marie Doe"));
    }

    @Test
    public void extraWhitespaceIsIgnored() {
        assertEquals("JD", ProfileInitials.fromName("  jane   doe  "));
    }

    @Test
    public void emptyNameFallsBackToQuestionMark() {
        assertEquals("?", ProfileInitials.fromName(""));
        assertEquals("?", ProfileInitials.fromName("   "));
        assertEquals("?", ProfileInitials.fromName(null));
    }
}

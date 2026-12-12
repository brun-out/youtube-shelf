package com.example

import com.example.util.SecurityCryptoHelper
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityCryptoHelperTest {
  @Test
  fun verifiesMatchingPinWithUniqueSalt() {
    val first = SecurityCryptoHelper.createSaltedHash("4829")
    val second = SecurityCryptoHelper.createSaltedHash("4829")

    assertNotEquals(first.saltHex, second.saltHex)
    assertNotEquals(first.hashHex, second.hashHex)
    assertTrue(SecurityCryptoHelper.verifySecret("4829", first.saltHex, first.hashHex))
    assertTrue(SecurityCryptoHelper.verifySecret("4829", second.saltHex, second.hashHex))
  }

  @Test
  fun rejectsWrongPinOrMalformedHash() {
    val salted = SecurityCryptoHelper.createSaltedHash("MyPass99")

    assertFalse(SecurityCryptoHelper.verifySecret("MyPass98", salted.saltHex, salted.hashHex))
    assertFalse(SecurityCryptoHelper.verifySecret("", salted.saltHex, salted.hashHex))
    assertFalse(SecurityCryptoHelper.verifySecret("MyPass99", "", salted.hashHex))
    assertFalse(SecurityCryptoHelper.verifySecret("MyPass99", "zz", salted.hashHex))
  }
}

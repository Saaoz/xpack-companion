package net.xpack.companion.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.security.MessageDigest;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import javax.net.ssl.SSLHandshakeException;
import org.junit.jupiter.api.Test;

class TlsTest {
    /** Empreintes publiées par Let's Encrypt : une faute de copie ou un autre certificat ferait échouer ce test. */
    @Test
    void lesRacinesSontCellesDeLetsEncrypt() throws Exception {
        X509Certificate[] roots = Tls.isrgRoots();
        assertEquals("96bcec06264976f37460779acf28c5a7cfe8a3c0aae11a8ffcee05c0bddf08c6", sha256(roots[0]));
        assertEquals("69729b8e15a86efc177a57afb7171dfc64add28c2fca8cf1507e34453ccb1470", sha256(roots[1]));
        for (X509Certificate root : roots) root.verify(root.getPublicKey());
    }

    @Test
    void unJavaRecentGardeSaConfiguration() {
        assertNull(Tls.socketFactory(), "Java 21 connaît déjà ISRG Root X1");
    }

    @Test
    void laFabriqueSeConstruitSansAucuneRacineDeJava() throws Exception {
        assertNotNull(Tls.factory(new X509Certificate[0], Tls.isrgRoots()));
    }

    @Test
    void distingueUnCertificatRefuseDUneCoupure() {
        SSLHandshakeException refused = new SSLHandshakeException("PKIX path building failed");
        refused.initCause(new CertificateException("unable to find valid certification path"));
        assertTrue(Tls.isCertificateRefused(refused));
        assertFalse(Tls.isCertificateRefused(new SSLHandshakeException("Remote host closed connection during handshake")));
        assertFalse(Tls.isCertificateRefused(new java.net.UnknownHostException("api")));
        assertFalse(Tls.isCertificateRefused(null));
        assertTrue(ApiClient.certificateRefusedResponse().certificateRefused());
        assertFalse(new ApiClient.Response(0, new com.google.gson.JsonObject()).certificateRefused());
    }

    private static String sha256(X509Certificate c) throws Exception {
        StringBuilder out = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(c.getEncoded())) out.append(String.format("%02x", b));
        return out.toString();
    }
}

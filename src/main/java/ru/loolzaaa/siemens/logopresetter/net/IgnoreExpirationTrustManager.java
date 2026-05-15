package ru.loolzaaa.siemens.logopresetter.net;

import javax.net.ssl.X509TrustManager;
import java.math.BigInteger;
import java.security.*;
import java.security.cert.CertificateEncodingException;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import java.util.Date;
import java.util.Set;

public class IgnoreExpirationTrustManager implements X509TrustManager {

    private final X509TrustManager innerTrustManager;

    public IgnoreExpirationTrustManager(X509TrustManager innerTrustManager) {
        this.innerTrustManager = innerTrustManager;
    }

    @Override
    public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException {
        this.innerTrustManager.checkClientTrusted(chain, authType);
    }

    @Override
    public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
        X509Certificate[] chain2 = Arrays.copyOf(chain, chain.length);
        X509Certificate[] newChain = new X509Certificate[chain2.length];
        for (int i = 0; i < chain2.length; i++) {
            newChain[i] = new EternalCertificate(chain2[i]);
        }
        this.innerTrustManager.checkServerTrusted(newChain, authType);
    }

    @Override
    public X509Certificate[] getAcceptedIssuers() {
        return this.innerTrustManager.getAcceptedIssuers();
    }

    private static class EternalCertificate extends X509Certificate {

        private final X509Certificate originalCertificate;

        public EternalCertificate(X509Certificate originalCertificate) {
            this.originalCertificate = originalCertificate;
        }

        @Override
        public void checkValidity() {
        }

        @Override
        public void checkValidity(Date date) {
        }

        @Override
        public int getVersion() {
            return this.originalCertificate.getVersion();
        }

        @Override
        public BigInteger getSerialNumber() {
            return this.originalCertificate.getSerialNumber();
        }

        @Override
        public Principal getIssuerDN() {
            return this.originalCertificate.getIssuerDN();
        }

        @Override
        public Principal getSubjectDN() {
            return this.originalCertificate.getSubjectDN();
        }

        @Override
        public Date getNotBefore() {
            return this.originalCertificate.getNotBefore();
        }

        @Override
        public Date getNotAfter() {
            return this.originalCertificate.getNotAfter();
        }

        @Override
        public byte[] getTBSCertificate() throws CertificateEncodingException {
            return this.originalCertificate.getTBSCertificate();
        }

        @Override
        public byte[] getSignature() {
            return this.originalCertificate.getSignature();
        }

        @Override
        public String getSigAlgName() {
            return this.originalCertificate.getSigAlgName();
        }

        @Override
        public String getSigAlgOID() {
            return this.originalCertificate.getSigAlgOID();
        }

        @Override
        public byte[] getSigAlgParams() {
            return this.originalCertificate.getSigAlgParams();
        }

        @Override
        public boolean[] getIssuerUniqueID() {
            return this.originalCertificate.getIssuerUniqueID();
        }

        @Override
        public boolean[] getSubjectUniqueID() {
            return this.originalCertificate.getSubjectUniqueID();
        }

        @Override
        public boolean[] getKeyUsage() {
            return this.originalCertificate.getKeyUsage();
        }

        @Override
        public int getBasicConstraints() {
            return this.originalCertificate.getBasicConstraints();
        }

        @Override
        public byte[] getEncoded() throws CertificateEncodingException {
            return this.originalCertificate.getEncoded();
        }

        @Override
        public void verify(PublicKey key) throws NoSuchAlgorithmException, SignatureException, InvalidKeyException, CertificateException, NoSuchProviderException {
            this.originalCertificate.verify(key);
        }

        @Override
        public void verify(PublicKey key, String sigProvider) throws NoSuchAlgorithmException, SignatureException, InvalidKeyException, CertificateException, NoSuchProviderException {
            this.originalCertificate.verify(key, sigProvider);
        }

        @Override
        public String toString() {
            return this.originalCertificate.toString();
        }

        @Override
        public PublicKey getPublicKey() {
            return this.originalCertificate.getPublicKey();
        }

        @Override
        public Set<String> getCriticalExtensionOIDs() {
            return this.originalCertificate.getCriticalExtensionOIDs();
        }

        @Override
        public byte[] getExtensionValue(String oid) {
            return this.originalCertificate.getExtensionValue(oid);
        }

        @Override
        public Set<String> getNonCriticalExtensionOIDs() {
            return this.originalCertificate.getNonCriticalExtensionOIDs();
        }

        @Override
        public boolean hasUnsupportedCriticalExtension() {
            return this.originalCertificate.hasUnsupportedCriticalExtension();
        }
    }
}

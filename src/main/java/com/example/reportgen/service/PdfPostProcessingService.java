package com.example.reportgen.service;

import jakarta.annotation.PostConstruct;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.documentinterchange.logicalstructure.PDMarkInfo;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.blend.BlendMode;
import org.apache.pdfbox.pdmodel.graphics.color.PDOutputIntent;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.PDSignature;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.SignatureInterface;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.SignatureOptions;
import org.apache.pdfbox.util.Matrix;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.cms.CMSProcessableByteArray;
import org.bouncycastle.cms.CMSSignedData;
import org.bouncycastle.cms.CMSSignedDataGenerator;
import org.bouncycastle.cms.jcajce.JcaSignerInfoGeneratorBuilder;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bouncycastle.operator.jcajce.JcaDigestCalculatorProviderBuilder;
import org.bouncycastle.util.io.Streams;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.security.*;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

@Service
public class PdfPostProcessingService {

    static {
        Security.addProvider(new BouncyCastleProvider());
    }

    @Value("${report.pdf.watermark.text:}")
    private String watermarkText;

    @Value("${report.pdf.watermark.opacity:0.15}")
    private float watermarkOpacity;

    @Value("${report.pdf.watermark.font-size:60}")
    private float watermarkFontSize;

    @Value("${report.pdf.pdfa.enabled:false}")
    private boolean pdfaEnabled;

    @Value("${report.pdf.signature.enabled:false}")
    private boolean signatureEnabled;

    @Value("${report.pdf.signature.keystore-path:}")
    private String keystorePath;

    @Value("${report.pdf.signature.keystore-password:changeit}")
    private String keystorePassword;

    @Value("${report.pdf.signature.alias:reportgen}")
    private String signatureAlias;

    private PrivateKey privateKey;
    private X509Certificate certificate;

    @PostConstruct
    public void init() throws Exception {
        if (signatureEnabled) {
            loadOrCreateSigningMaterial();
        }
    }

    public byte[] process(byte[] pdfBytes) {
        try (PDDocument doc = Loader.loadPDF(pdfBytes)) {
            if (watermarkText != null && !watermarkText.isBlank()) {
                addWatermark(doc);
            }
            if (pdfaEnabled) {
                addPdfaMetadata(doc);
            }
            if (signatureEnabled && privateKey != null) {
                addSignature(doc);
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("PDF post-processing failed", e);
        } catch (Exception e) {
            throw new RuntimeException("PDF signing failed", e);
        }
    }

    private void addWatermark(PDDocument doc) throws IOException {
        for (PDPage page : doc.getPages()) {
            PDRectangle box = page.getMediaBox();
            float cx = box.getWidth() / 2f;
            float cy = box.getHeight() / 2f;

            PDExtendedGraphicsState gs = new PDExtendedGraphicsState();
            gs.setNonStrokingAlphaConstant(watermarkOpacity);
            gs.setBlendMode(BlendMode.MULTIPLY);

            PDPageContentStream cs = new PDPageContentStream(doc, page,
                    PDPageContentStream.AppendMode.APPEND, true, true);
            cs.setGraphicsStateParameters(gs);
            cs.setNonStrokingColor(0.6f, 0.6f, 0.6f);
            cs.beginText();

            // PDFBox 3.x: Standard 14 fonts are constructed via Standard14Fonts.FontName enum
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            cs.setFont(font, watermarkFontSize);

            float tw = font.getStringWidth(watermarkText) / 1000f * watermarkFontSize;
            double r = Math.toRadians(45);
            float cos = (float) Math.cos(r), sin = (float) Math.sin(r);
            float tx = cx - (tw / 2f) * cos;
            float ty = cy - (tw / 2f) * sin;

            cs.setTextMatrix(new Matrix(cos, sin, -sin, cos, tx, ty));
            cs.showText(watermarkText);
            cs.endText();
            cs.close();
        }
    }

    private void addPdfaMetadata(PDDocument doc) throws IOException {
        // XMP metadata declaring PDF/A-2b conformance
        String xmp = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n" +
                "<x:xmpmeta xmlns:x=\"adobe:ns:meta/\">\n" +
                "  <rdf:RDF xmlns:rdf=\"http://www.w3.org/1999/02/22-rdf-syntax-ns#\">\n" +
                "    <rdf:Description rdf:about=\"\" xmlns:pdfaid=\"http://www.aiim.org/pdfa/ns/id/\">\n" +
                "      <pdfaid:part>2</pdfaid:part>\n" +
                "      <pdfaid:conformance>B</pdfaid:conformance>\n" +
                "    </rdf:Description>\n" +
                "  </rdf:RDF>\n" +
                "</x:xmpmeta>";

        var metadata = new org.apache.pdfbox.pdmodel.common.PDMetadata(doc);
        metadata.importXMPMetadata(xmp.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        doc.getDocumentCatalog().setMetadata(metadata);

        // Tagged PDF flag (PDF/A requirement)
        PDMarkInfo markInfo = new PDMarkInfo();
        markInfo.setMarked(true);
        doc.getDocumentCatalog().setMarkInfo(markInfo);

        // sRGB OutputIntent (requires ICC profile resource)
        try (InputStream icc = getClass().getResourceAsStream("/icc/sRGB.icc")) {
            if (icc != null) {
                PDOutputIntent intent = new PDOutputIntent(doc, icc);
                intent.setInfo("sRGB IEC61966-2.1");
                intent.setOutputCondition("sRGB IEC61966-2.1");
                intent.setOutputConditionIdentifier("sRGB");
                intent.setRegistryName("http://www.color.org");
                doc.getDocumentCatalog().addOutputIntent(intent);
            }
        }

        var info = doc.getDocumentInformation();
        info.setProducer("Report Generator (Playwright + PDFBox)");
        info.setCreator("Report Generator");
        info.setTitle("Generated Report");
    }

    private void loadOrCreateSigningMaterial() throws Exception {
        if (keystorePath != null && !keystorePath.isBlank()) {
            KeyStore ks = KeyStore.getInstance("PKCS12", "BC");
            try (FileInputStream fis = new FileInputStream(keystorePath)) {
                ks.load(fis, keystorePassword.toCharArray());
            }
            privateKey = (PrivateKey) ks.getKey(signatureAlias, keystorePassword.toCharArray());
            certificate = (X509Certificate) ks.getCertificate(signatureAlias);
        } else {
            // Auto-generate a 2048-bit RSA self-signed certificate
            KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA", "BC");
            gen.initialize(2048);
            KeyPair pair = gen.generateKeyPair();
            privateKey = pair.getPrivate();

            var dn = new org.bouncycastle.asn1.x500.X500Name("CN=Report Generator, O=Example, C=US");
            Date from = new Date();
            Date to = new Date(from.getTime() + 365L * 24 * 60 * 60 * 1000);
            var sn = BigInteger.valueOf(from.getTime());

            var builder = new JcaX509v3CertificateBuilder(dn, sn, from, to, dn, pair.getPublic());
            var signer = new JcaContentSignerBuilder("SHA256withRSA")
                    .setProvider("BC").build(pair.getPrivate());
            certificate = new JcaX509CertificateConverter()
                    .setProvider("BC").getCertificate(builder.build(signer));
        }
    }

    private void addSignature(PDDocument doc) throws IOException {
        PDSignature signature = new PDSignature();
        signature.setFilter(PDSignature.FILTER_ADOBE_PPKLITE);
        signature.setSubFilter(PDSignature.SUBFILTER_ADBE_PKCS7_DETACHED);
        signature.setName("Report Generator");
        signature.setLocation("Automated Signing");
        signature.setReason("Document integrity and authenticity");
        signature.setSignDate(Calendar.getInstance());

        SignatureOptions options = new SignatureOptions();
        options.setPreferredSignatureSize(8192);

        SignatureInterface sigInterface = content -> {
            try {
                byte[] data = Streams.readAll(content);
                return createDetachedCmsSignature(data);
            } catch (Exception e) {
                throw new IOException("CMS signing failed", e);
            }
        };

        doc.addSignature(signature, sigInterface, options);
    }

    private byte[] createDetachedCmsSignature(byte[] data) throws Exception {
        var msg = new CMSProcessableByteArray(data);
        var builder = new JcaSignerInfoGeneratorBuilder(
                new JcaDigestCalculatorProviderBuilder().setProvider("BC").build());
        var signerInfo = builder.build(
                new JcaContentSignerBuilder("SHA256withRSA").setProvider("BC").build(privateKey),
                certificate);

        var gen = new CMSSignedDataGenerator();
        gen.addSignerInfoGenerator(signerInfo);
        List<X509Certificate> certs = new ArrayList<>();
        certs.add(certificate);
        gen.addCertificates(new org.bouncycastle.cert.jcajce.JcaCertStore(certs));

        CMSSignedData signed = gen.generate(msg, false); // false = detached signature
        return signed.getEncoded();
    }
}
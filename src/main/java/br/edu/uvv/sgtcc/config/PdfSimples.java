package br.edu.uvv.sgtcc.config;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Gera um PDF de uma página com texto simples, sem bibliotecas externas.
 * Usado só para que os dados de exemplo tenham arquivos reais para download.
 */
final class PdfSimples {

    private PdfSimples() {
    }

    static byte[] gerar(String titulo, List<String> linhas) {
        StringBuilder texto = new StringBuilder();
        texto.append("BT /F1 18 Tf 60 770 Td (").append(escapar(titulo)).append(") Tj ET\n");
        int y = 735;
        for (String linha : linhas) {
            texto.append("BT /F2 12 Tf 60 ").append(y).append(" Td (").append(escapar(linha)).append(") Tj ET\n");
            y -= 20;
        }
        byte[] conteudo = texto.toString().getBytes(StandardCharsets.ISO_8859_1);

        List<String> objetos = List.of(
                "<< /Type /Catalog /Pages 2 0 R >>",
                "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
                        + "/Resources << /Font << /F1 4 0 R /F2 5 0 R >> >> /Contents 6 0 R >>",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>");

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        List<Integer> posicoes = new ArrayList<>();
        escrever(pdf, "%PDF-1.4\n");
        for (int i = 0; i < objetos.size(); i++) {
            posicoes.add(pdf.size());
            escrever(pdf, (i + 1) + " 0 obj\n" + objetos.get(i) + "\nendobj\n");
        }
        posicoes.add(pdf.size());
        escrever(pdf, "6 0 obj\n<< /Length " + conteudo.length + " >>\nstream\n");
        pdf.writeBytes(conteudo);
        escrever(pdf, "endstream\nendobj\n");

        int inicioXref = pdf.size();
        StringBuilder xref = new StringBuilder("xref\n0 7\n0000000000 65535 f \n");
        for (int posicao : posicoes) {
            xref.append(String.format("%010d 00000 n \n", posicao));
        }
        xref.append("trailer\n<< /Size 7 /Root 1 0 R >>\nstartxref\n").append(inicioXref).append("\n%%EOF\n");
        escrever(pdf, xref.toString());
        return pdf.toByteArray();
    }

    private static void escrever(ByteArrayOutputStream saida, String texto) {
        saida.writeBytes(texto.getBytes(StandardCharsets.ISO_8859_1));
    }

    private static String escapar(String texto) {
        return texto.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }
}

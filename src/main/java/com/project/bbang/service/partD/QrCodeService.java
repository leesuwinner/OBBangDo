package com.project.bbang.service.partD;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Service
/* 토큰을 QR 이미지로 변환 */
public class QrCodeService {
    private static final int QR_SIZE = 300;

    // 최종 이미지 데이터를 반환하기 위해 byte[] 사용
    // WriterException : QR 코드 인코딩 과정에서 발생하는 예외
    // IOException : 이미지 데이터 입출력 과정에서 발생하는 예외
    public byte[] generateQrCode(String token) throws WriterException, IOException {// ZXing 라이브러리에서 QR코드를 인코딩하는 과정에 사용되는 체크 예외

        // QR 코드 데이터 생성
        // new QRCodeWriter - QR 코드 생성 객체
        // new QRCodeWriter().encode(QR에 담을 데이터, 바코드 종류, 가로크기, 세로크기);
        BitMatrix bitMatrix = new QRCodeWriter().encode(token, BarcodeFormat.QR_CODE, QR_SIZE, QR_SIZE);

        // 이미지 데이터 저장 객체 생성
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        // PNG 이미지 변환 및 데이터 저장
        MatrixToImageWriter.writeToStream(bitMatrix, "PNG", outputStream);

        // 이미지 바이트 데이터 전환
        return outputStream.toByteArray();
    }
}

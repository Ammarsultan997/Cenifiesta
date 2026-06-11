package com.simplilearn.capstone2.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.simplilearn.capstone2.entity.OrderDetail;
import com.simplilearn.capstone2.entity.Seat;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class QrCodeService {

	private static final int QR_WIDTH = 200;
	private static final int QR_HEIGHT = 200;

	/**
	 * Generates a QR code image (PNG) as Base64 from order ticket info.
	 * Content: orderId, movie name, show time, seat numbers (display-only).
	 */
	public String generateQrCodeBase64(OrderDetail order) throws WriterException, IOException {
		String content = buildQrContent(order);
		QRCodeWriter qrCodeWriter = new QRCodeWriter();
		java.util.Map<EncodeHintType, Object> hints = new java.util.HashMap<>();
		hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");

		BitMatrix bitMatrix = qrCodeWriter.encode(content, BarcodeFormat.QR_CODE, QR_WIDTH, QR_HEIGHT, hints);

		ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
		MatrixToImageWriter.writeToStream(bitMatrix, "PNG", outputStream);
		byte[] bytes = outputStream.toByteArray();
		return Base64.getEncoder().encodeToString(bytes);
	}

	private String buildQrContent(OrderDetail order) {
		String movieName = order.getMovieTicket() != null ? order.getMovieTicket().getMovieName() : "";
		String showTime = order.getMovieTicket() != null && order.getMovieTicket().getShowTime() != null
				? order.getMovieTicket().getShowTime().toString()
				: "";
		String seatNumbers = "";
		if (order.getSeats() != null && !order.getSeats().isEmpty()) {
			seatNumbers = order.getSeats().stream()
					.map(Seat::getSeatNumber)
					.collect(Collectors.joining(", "));
		}
		return String.format("Order:%d|Movie:%s|Show:%s|Seats:%s",
				order.getOrderId(), movieName, showTime, seatNumbers);
	}
}

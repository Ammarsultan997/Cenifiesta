package com.simplilearn.capstone2.service;

import com.simplilearn.capstone2.entity.OrderDetail;
import com.simplilearn.capstone2.entity.Seat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import javax.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class BookingEmailService {

	private static final Logger log = LoggerFactory.getLogger(BookingEmailService.class);

	public enum CancelReason {
		USER, ADMIN, PAYMENT_EXPIRED
	}

	@Autowired(required = false)
	private JavaMailSender mailSender;

	@Value("${app.mail.enabled:false}")
	private boolean mailEnabled;

	@Value("${app.mail.from:noreply@cinefiesta.local}")
	private String fromAddress;

	@Value("${app.mail.from-name:CineFiesta}")
	private String fromName;

	private static final DateTimeFormatter SHOW_TIME_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a");

	public void sendOrderPending(OrderDetail order) {
		String to = resolveRecipient(order);
		if (to == null) {
			log.warn("No email address for order {}; skipping pending notification.", order.getOrderId());
			return;
		}
		String subject = "Booking received — order #" + order.getOrderId() + " (payment pending)";
		String html = buildPendingBody(order);
		sendHtml(to, subject, html, null);
	}

	public void sendOrderConfirmedWithTicket(OrderDetail order) {
		String to = resolveRecipient(order);
		if (to == null) {
			log.warn("No email address for order {}; skipping confirmation email.", order.getOrderId());
			return;
		}
		String subject = "Your tickets are confirmed — order #" + order.getOrderId();
		byte[] qrPng = decodeQrPng(order);
		String html = buildConfirmedBody(order, qrPng != null);
		sendHtml(to, subject, html, qrPng);
	}

	public void sendOrderCanceled(OrderDetail order, CancelReason reason) {
		String to = resolveRecipient(order);
		if (to == null) {
			log.warn("No email address for order {}; skipping cancellation email.", order.getOrderId());
			return;
		}
		String subject;
		if (reason == CancelReason.PAYMENT_EXPIRED) {
			subject = "Booking canceled (payment not completed) — order #" + order.getOrderId();
		} else {
			subject = "Booking canceled — order #" + order.getOrderId();
		}
		String html = buildCanceledBody(order, reason);
		sendHtml(to, subject, html, null);
	}

	public void sendOrderRevertedToPendingByAdmin(OrderDetail order) {
		String to = resolveRecipient(order);
		if (to == null) {
			log.warn("No email address for order {}; skipping reverted-to-pending notification.", order.getOrderId());
			return;
		}
		String subject = "Booking updated by cinema — order #" + order.getOrderId() + " (no longer confirmed)";
		String html = buildRevertedToPendingBody(order);
		sendHtml(to, subject, html, null);
	}

	private String resolveRecipient(OrderDetail order) {
		if (order.getContactEmail() != null && !order.getContactEmail().isBlank()) {
			return order.getContactEmail().trim();
		}
		if (order.getUser() != null && order.getUser().getUserName() != null) {
			String un = order.getUser().getUserName().trim();
			if (un.contains("@")) {
				return un;
			}
		}
		return null;
	}

	private byte[] decodeQrPng(OrderDetail order) {
		String b64 = order.getQrCodeImageBase64();
		if (b64 == null || b64.isEmpty()) {
			return null;
		}
		try {
			return Base64.getDecoder().decode(b64);
		} catch (IllegalArgumentException e) {
			log.warn("Invalid QR base64 for order {}", order.getOrderId());
			return null;
		}
	}

	private void sendHtml(String to, String subject, String html, byte[] qrPng) {
		if (!mailEnabled) {
			log.warn("Mail disabled; skipped: {}", subject);
			return;
		}
		if (mailSender == null) {
			log.warn("Mail not configured; skipped: {}", subject);
			return;
		}
		try {
			MimeMessage message = mailSender.createMimeMessage();
			MimeMessageHelper helper = new MimeMessageHelper(message, qrPng != null, StandardCharsets.UTF_8.name());
			helper.setFrom(fromAddress, fromName);
			helper.setTo(to);
			helper.setSubject(subject);
			if (qrPng != null && qrPng.length > 0) {
				helper.setText(html, true);
				helper.addInline("ticketQr", new ByteArrayResource(qrPng), "image/png");
			} else {
				helper.setText(html, true);
			}
			mailSender.send(message);
			log.info("Sent email: {} to {}", subject, to);
		} catch (Exception e) {
			log.error("Failed to send email '{}' to {}: {}", subject, to, e.getMessage(), e);
		}
	}

	private String buildPendingBody(OrderDetail order) {
		return commonStyle()
				+ "<h2>We received your booking</h2>"
				+ "<p>Hi " + esc(order.getOrderFullname()) + ",</p>"
				+ "<p>Your order <strong>#" + order.getOrderId() + "</strong> is <strong>pending payment</strong>.</p>"
				+ orderSummaryBlock(order)
				+ "<p>Complete payment on the website to confirm your tickets. You will receive another email when payment is confirmed.</p>"
				+ "</div></body></html>";
	}

	private String buildConfirmedBody(OrderDetail order, boolean hasQr) {
		String qrBlock = hasQr
				? "<p>Show this QR code at the entrance:</p><p><img src=\"cid:ticketQr\" alt=\"Ticket QR\" width=\"200\" height=\"200\"/></p>"
				: "<p><em>QR code could not be attached; please open your order on the website.</em></p>";
		return commonStyle()
				+ "<h2>Payment confirmed — your tickets</h2>"
				+ "<p>Hi " + esc(order.getOrderFullname()) + ",</p>"
				+ "<p>Your booking <strong>#" + order.getOrderId() + "</strong> is <strong>confirmed</strong>.</p>"
				+ orderSummaryBlock(order)
				+ (order.getTransactionId() != null ? "<p>Transaction ID: <code>" + esc(order.getTransactionId()) + "</code></p>" : "")
				+ qrBlock
				+ "<p>Enjoy the show!</p>"
				+ "</div></body></html>";
	}

	private String buildCanceledBody(OrderDetail order, CancelReason reason) {
		String why;
		if (reason == CancelReason.USER) {
			why = "You canceled this booking from the website.";
		} else if (reason == CancelReason.ADMIN) {
			why = "Your booking was canceled by the cinema (admin).";
		} else {
			why = "Payment was not completed in time, so this booking was automatically canceled.";
		}
		return commonStyle()
				+ "<h2>Booking canceled</h2>"
				+ "<p>Hi " + esc(order.getOrderFullname()) + ",</p>"
				+ "<p>Order <strong>#" + order.getOrderId() + "</strong> is now <strong>canceled</strong>.</p>"
				+ "<p>" + esc(why) + "</p>"
				+ orderSummaryBlock(order)
				+ "</div></body></html>";
	}

	private String buildRevertedToPendingBody(OrderDetail order) {
		return commonStyle()
				+ "<h2>Your confirmed booking was updated</h2>"
				+ "<p>Hi " + esc(order.getOrderFullname()) + ",</p>"
				+ "<p>The cinema has changed order <strong>#" + order.getOrderId() + "</strong> from "
				+ "<strong>confirmed</strong> to <strong>pending</strong>.</p>"
				+ "<p>Your previous digital ticket is <strong>no longer valid</strong>, reserved seats have been released, "
				+ "and any completed payment for this order has been marked as <strong>refunded</strong> in our system.</p>"
				+ "<p>Order details below are for your records. If you still plan to attend, please contact the cinema or place a new booking.</p>"
				+ orderSummaryBlock(order)
				+ "</div></body></html>";
	}

	private String orderSummaryBlock(OrderDetail order) {
		String movie = order.getMovieTicket() != null ? order.getMovieTicket().getMovieName() : "—";
		String show = "—";
		if (order.getMovieTicket() != null && order.getMovieTicket().getShowTime() != null) {
			try {
				show = order.getMovieTicket().getShowTime().format(SHOW_TIME_FMT);
			} catch (Exception e) {
				show = order.getMovieTicket().getShowTime().toString();
			}
		}
		String seats = formatSeats(order.getSeats());
		String branch = "";
		if (order.getMovieTicket() != null && order.getMovieTicket().getSalle() != null) {
			branch = order.getMovieTicket().getSalle().getSalleName();
			if (order.getMovieTicket().getSalle().getBranch() != null
					&& order.getMovieTicket().getSalle().getBranch().getBranchName() != null) {
				branch = order.getMovieTicket().getSalle().getBranch().getBranchName() + " — " + branch;
			}
		}
		return "<table style=\"border-collapse:collapse;margin:12px 0;\">"
				+ row("Movie", esc(movie))
				+ row("Show time", esc(show))
				+ (!branch.isEmpty() ? row("Location", esc(branch)) : "")
				+ row("Seats", esc(seats))
				+ row("Total", String.format("$%.2f", order.getOrderAmount()))
				+ "</table>";
	}

	private static String row(String k, String v) {
		return "<tr><td style=\"padding:4px 12px 4px 0;font-weight:bold;\">" + esc(k) + "</td><td>" + v + "</td></tr>";
	}

	private static String formatSeats(List<Seat> seats) {
		if (seats == null || seats.isEmpty()) {
			return "—";
		}
		return seats.stream().map(Seat::getSeatNumber).collect(Collectors.joining(", "));
	}

	private static String commonStyle() {
		return "<!DOCTYPE html><html><head><meta charset=\"UTF-8\"></head><body style=\"font-family:Segoe UI,Arial,sans-serif;color:#222;\">"
				+ "<div style=\"max-width:560px;margin:0 auto;\">";
	}

	private static String esc(String s) {
		if (s == null) {
			return "";
		}
		return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
	}
}

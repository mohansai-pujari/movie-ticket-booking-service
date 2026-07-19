package com.movieticket.booking.bookings.controller;

import com.movieticket.booking.bookings.dto.BookingRequest;
import com.movieticket.booking.bookings.dto.BookingResponse;
import com.movieticket.booking.bookings.dto.CancelBookingResponse;
import com.movieticket.booking.bookings.dto.UserBookingsResponse;
import com.movieticket.booking.bookings.service.BookingService;
import com.movieticket.booking.commonutil.constant.ApiConstants;
import com.movieticket.booking.commonutil.constant.ApiTags;
import com.movieticket.booking.commonutil.constant.HeaderConstants;
import com.movieticket.booking.commonutil.enums.InvoiceType;
import com.movieticket.booking.commonutil.enums.PaymentType;
import com.movieticket.booking.invoice.dto.InvoiceResponse;
import com.movieticket.booking.payment.dto.PaymentResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiConstants.API_BOOKINGS)
@Tag(name = ApiTags.BOOKINGS, description = "Step 4 — Create booking, payments, invoices, cancellation")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @Operation(
            summary = "Create booking",
            description = """
                    Runs the full booking workflow: validate → lock seat → charge payment → confirm.

                    Send header `Idempotency-Key` to safely retry on network timeout (same key + same body returns existing booking).

                    Supported gateways: RAZORPAY, PAYTM, BHIM, STRIPE.
                    """)
    public ResponseEntity<BookingResponse> createBooking(
            @Valid @RequestBody BookingRequest request,
            @Parameter(description = "Unique key per booking attempt; reuse on retry")
            @RequestHeader(value = HeaderConstants.IDEMPOTENCY_KEY, required = false) String idempotencyKey) {
        BookingResponse response = bookingService.createBooking(request, idempotencyKey);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "List user bookings",
            description = "Default: ongoing events. Pass `eventFilter=upcomingevents` for future shows only.")
    public ResponseEntity<UserBookingsResponse> listUserBookings(
            @Parameter(description = "Client user identifier") @RequestParam String userReference,
            @Parameter(description = "Omit for ongoing; `upcomingevents` for future shows")
            @RequestParam(required = false) String eventFilter) {
        return ResponseEntity.ok(bookingService.listUserBookings(userReference, eventFilter));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get booking",
            description = "Returns booking status, pricing breakdown, and nested payment summary.")
    public ResponseEntity<BookingResponse> getBooking(
            @Parameter(description = "Booking id") @PathVariable Long id) {
        return ResponseEntity.ok(bookingService.getBooking(id));
    }

    @GetMapping("/{id}/payment")
    @Operation(summary = "Get payment record",
            description = """
                    Returns a persisted payment row. Charge and refund are separate records.

                    - `type=CHARGE` (default) — original booking payment
                    - `type=REFUND` — refund record after cancellation
                    """)
    public ResponseEntity<PaymentResponse> getPayment(
            @PathVariable Long id,
            @Parameter(description = "CHARGE or REFUND") @RequestParam(defaultValue = "CHARGE") PaymentType type) {
        return ResponseEntity.ok(bookingService.getPayment(id, type));
    }

    @GetMapping("/{id}/invoice")
    @Operation(summary = "Get invoice",
            description = "Returns PAYMENT or REFUND invoice. Refund invoice total = ticket + ticket GST only.")
    public ResponseEntity<InvoiceResponse> getInvoice(
            @PathVariable Long id,
            @Parameter(description = "Must match booking owner") @RequestParam String userReference,
            @Parameter(description = "PAYMENT or REFUND") @RequestParam(defaultValue = "PAYMENT") InvoiceType type) {
        return ResponseEntity.ok(bookingService.getInvoice(id, type, userReference));
    }

    @GetMapping("/{id}/invoices")
    @Operation(summary = "List all invoices (audit)",
            description = "Returns all persisted invoices for a booking (PAYMENT + REFUND), ordered by issue time.")
    public ResponseEntity<List<InvoiceResponse>> listInvoices(
            @PathVariable Long id,
            @Parameter(description = "Must match booking owner") @RequestParam String userReference) {
        return ResponseEntity.ok(bookingService.listInvoices(id, userReference));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancel booking",
            description = """
                    Cancels a CONFIRMED booking when theater cancellation is AVAILABLE and within the cancellation window.

                    Creates a separate REFUND payment record (charge unchanged). Refund amount = ticket + ticket GST only.
                    Convenience fee and its GST are not refunded.
                    """)
    public ResponseEntity<CancelBookingResponse> cancelBooking(
            @PathVariable Long id,
            @Parameter(description = "Must match booking owner") @RequestParam String userReference) {
        return ResponseEntity.ok(bookingService.cancelBooking(id, userReference));
    }
}

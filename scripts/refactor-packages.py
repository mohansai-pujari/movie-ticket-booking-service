#!/usr/bin/env python3
"""Reorganize Java sources into domain packages with controller/dto/entity/dao/service layers."""

from __future__ import annotations

import os
import re
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MAIN = ROOT / "src/main/java/com/movieticket/booking"
TEST = ROOT / "src/test/java/com/movieticket/booking"

# relative path under booking/ -> new relative path under booking/
MOVES: dict[str, str] = {
    # commonutil
    "enums/BookingStatus.java": "commonutil/enums/BookingStatus.java",
    "enums/DiscountType.java": "commonutil/enums/DiscountType.java",
    "enums/InvoiceType.java": "commonutil/enums/InvoiceType.java",
    "enums/PaymentFailureScenario.java": "commonutil/enums/PaymentFailureScenario.java",
    "enums/PaymentGateway.java": "commonutil/enums/PaymentGateway.java",
    "enums/PaymentStatus.java": "commonutil/enums/PaymentStatus.java",
    "enums/PricingTier.java": "commonutil/enums/PricingTier.java",
    "enums/SagaStepStatus.java": "commonutil/enums/SagaStepStatus.java",
    "enums/SeatType.java": "commonutil/enums/SeatType.java",
    "enums/ShowSeatStatus.java": "commonutil/enums/ShowSeatStatus.java",
    "constant/ApiConstants.java": "commonutil/constant/ApiConstants.java",
    "constant/BookingConstants.java": "commonutil/constant/BookingConstants.java",
    "constant/ErrorCodes.java": "commonutil/constant/ErrorCodes.java",
    "constant/EventFilterConstants.java": "commonutil/constant/EventFilterConstants.java",
    "constant/HeaderConstants.java": "commonutil/constant/HeaderConstants.java",
    "constant/HealthConstants.java": "commonutil/constant/HealthConstants.java",
    "constant/SagaStepNames.java": "commonutil/constant/SagaStepNames.java",
    "exception/BookingException.java": "commonutil/exception/BookingException.java",
    "exception/BookingNotCancellableException.java": "commonutil/exception/BookingNotCancellableException.java",
    "exception/CancellationNotEnabledException.java": "commonutil/exception/CancellationNotEnabledException.java",
    "exception/CancellationWindowClosedException.java": "commonutil/exception/CancellationWindowClosedException.java",
    "exception/InvalidDiscountCodeException.java": "commonutil/exception/InvalidDiscountCodeException.java",
    "exception/InvalidPaymentGatewayException.java": "commonutil/exception/InvalidPaymentGatewayException.java",
    "exception/InvalidSeatForShowException.java": "commonutil/exception/InvalidSeatForShowException.java",
    "exception/InvoiceNotAvailableException.java": "commonutil/exception/InvoiceNotAvailableException.java",
    "exception/PaymentFailedException.java": "commonutil/exception/PaymentFailedException.java",
    "exception/PaymentGatewayException.java": "commonutil/exception/PaymentGatewayException.java",
    "exception/ResourceNotFoundException.java": "commonutil/exception/ResourceNotFoundException.java",
    "exception/SagaExecutionException.java": "commonutil/exception/SagaExecutionException.java",
    "exception/SeatUnavailableException.java": "commonutil/exception/SeatUnavailableException.java",
    "exception/ShowAlreadyStartedException.java": "commonutil/exception/ShowAlreadyStartedException.java",
    "exception/UnauthorizedBookingAccessException.java": "commonutil/exception/UnauthorizedBookingAccessException.java",
    "exception/ValidationException.java": "commonutil/exception/ValidationException.java",
    "handler/GlobalExceptionHandler.java": "commonutil/handler/GlobalExceptionHandler.java",
    "entity/BaseEntity.java": "commonutil/entity/BaseEntity.java",
    "dto/response/ErrorResponse.java": "commonutil/dto/ErrorResponse.java",
    # movies
    "controller/MovieController.java": "movies/controller/MovieController.java",
    "dto/response/MovieResponse.java": "movies/dto/MovieResponse.java",
    "entity/Movie.java": "movies/entity/Movie.java",
    "dao/MovieDao.java": "movies/dao/MovieDao.java",
    "service/MovieService.java": "movies/service/MovieService.java",
    "service/impl/MovieServiceImpl.java": "movies/service/MovieServiceImpl.java",
    # shows
    "controller/ShowController.java": "shows/controller/ShowController.java",
    "dto/response/ShowResponse.java": "shows/dto/ShowResponse.java",
    "entity/Show.java": "shows/entity/Show.java",
    "dao/ShowDao.java": "shows/dao/ShowDao.java",
    "service/ShowService.java": "shows/service/ShowService.java",
    "service/impl/ShowServiceImpl.java": "shows/service/ShowServiceImpl.java",
    # theaters
    "entity/Theater.java": "theaters/entity/Theater.java",
    "dao/TheaterDao.java": "theaters/dao/TheaterDao.java",
    # seats
    "dto/response/ShowSeatResponse.java": "seats/dto/ShowSeatResponse.java",
    "entity/Seat.java": "seats/entity/Seat.java",
    "entity/ShowSeat.java": "seats/entity/ShowSeat.java",
    "dao/SeatDao.java": "seats/dao/SeatDao.java",
    "dao/ShowSeatDao.java": "seats/dao/ShowSeatDao.java",
    "service/ShowSeatService.java": "seats/service/ShowSeatService.java",
    "service/impl/ShowSeatServiceImpl.java": "seats/service/ShowSeatServiceImpl.java",
    # bookings
    "controller/BookingController.java": "bookings/controller/BookingController.java",
    "dto/request/BookingRequest.java": "bookings/dto/BookingRequest.java",
    "dto/response/BookingResponse.java": "bookings/dto/BookingResponse.java",
    "dto/response/CancelBookingResponse.java": "bookings/dto/CancelBookingResponse.java",
    "dto/response/UserBookingSummaryResponse.java": "bookings/dto/UserBookingSummaryResponse.java",
    "dto/response/UserBookingsResponse.java": "bookings/dto/UserBookingsResponse.java",
    "entity/Booking.java": "bookings/entity/Booking.java",
    "entity/BookingSeat.java": "bookings/entity/BookingSeat.java",
    "entity/SagaStepLog.java": "bookings/entity/SagaStepLog.java",
    "dao/BookingDao.java": "bookings/dao/BookingDao.java",
    "dao/BookingSeatDao.java": "bookings/dao/BookingSeatDao.java",
    "dao/SagaStepLogDao.java": "bookings/dao/SagaStepLogDao.java",
    "service/BookingService.java": "bookings/service/BookingService.java",
    "service/impl/BookingServiceImpl.java": "bookings/service/BookingServiceImpl.java",
    "service/BookingCancellationService.java": "bookings/service/BookingCancellationService.java",
    "service/impl/BookingCancellationServiceImpl.java": "bookings/service/BookingCancellationServiceImpl.java",
    "service/UserBookingQueryService.java": "bookings/service/UserBookingQueryService.java",
    "service/impl/UserBookingQueryServiceImpl.java": "bookings/service/UserBookingQueryServiceImpl.java",
    "service/IdempotentBookingLookup.java": "bookings/service/IdempotentBookingLookup.java",
    "service/impl/IdempotentBookingLookupImpl.java": "bookings/service/IdempotentBookingLookupImpl.java",
    "service/impl/BookingMapper.java": "bookings/service/BookingMapper.java",
    "service/impl/BookingPricingMapper.java": "bookings/service/BookingPricingMapper.java",
    "service/impl/BookingSagaTransactionService.java": "bookings/service/BookingSagaTransactionService.java",
    "service/SagaStepLogService.java": "bookings/service/SagaStepLogService.java",
    "service/impl/SagaStepLogServiceImpl.java": "bookings/service/SagaStepLogServiceImpl.java",
    "application/facade/BookingFacade.java": "bookings/facade/BookingFacade.java",
    "application/saga/BookingSagaOrchestrator.java": "bookings/saga/BookingSagaOrchestrator.java",
    "application/saga/SagaContext.java": "bookings/saga/SagaContext.java",
    "application/saga/SagaStep.java": "bookings/saga/SagaStep.java",
    "application/saga/step/ValidateBookingStep.java": "bookings/saga/step/ValidateBookingStep.java",
    "application/saga/step/LockSeatAndCreateBookingStep.java": "bookings/saga/step/LockSeatAndCreateBookingStep.java",
    "application/saga/step/ProcessPaymentStep.java": "bookings/saga/step/ProcessPaymentStep.java",
    "application/saga/step/ConfirmBookingStep.java": "bookings/saga/step/ConfirmBookingStep.java",
    "config/BookingProperties.java": "bookings/config/BookingProperties.java",
    # discounts
    "entity/DiscountCode.java": "discounts/entity/DiscountCode.java",
    "dao/DiscountCodeDao.java": "discounts/dao/DiscountCodeDao.java",
    "service/DiscountCodeService.java": "discounts/service/DiscountCodeService.java",
    "service/impl/DiscountCodeServiceImpl.java": "discounts/service/DiscountCodeServiceImpl.java",
    "service/discount/DiscountCalculationContext.java": "discounts/service/DiscountCalculationContext.java",
    # pricing
    "dto/response/PriceBreakdown.java": "pricing/dto/PriceBreakdown.java",
    "config/PricingProperties.java": "pricing/config/PricingProperties.java",
    "service/PricingService.java": "pricing/service/PricingService.java",
    "service/impl/PricingServiceImpl.java": "pricing/service/PricingServiceImpl.java",
    # payment
    "entity/Payment.java": "payment/entity/Payment.java",
    "dao/PaymentDao.java": "payment/dao/PaymentDao.java",
    "service/PaymentService.java": "payment/service/PaymentService.java",
    "service/impl/PaymentServiceImpl.java": "payment/service/PaymentServiceImpl.java",
    "application/payment/AbstractMockPaymentGateway.java": "payment/gateway/AbstractMockPaymentGateway.java",
    "application/payment/MockPaymentScenarioResolver.java": "payment/gateway/MockPaymentScenarioResolver.java",
    "application/payment/PaymentGatewayFactory.java": "payment/gateway/PaymentGatewayFactory.java",
    "application/payment/PaymentGatewayStrategy.java": "payment/gateway/PaymentGatewayStrategy.java",
    "application/payment/PaymentRequest.java": "payment/gateway/PaymentRequest.java",
    "application/payment/PaymentResult.java": "payment/gateway/PaymentResult.java",
    "application/payment/mock/BhimMockGateway.java": "payment/gateway/mock/BhimMockGateway.java",
    "application/payment/mock/PaytmMockGateway.java": "payment/gateway/mock/PaytmMockGateway.java",
    "application/payment/mock/RazorpayMockGateway.java": "payment/gateway/mock/RazorpayMockGateway.java",
    # invoice
    "entity/Invoice.java": "invoice/entity/Invoice.java",
    "dao/InvoiceDao.java": "invoice/dao/InvoiceDao.java",
    "dto/response/InvoiceResponse.java": "invoice/dto/InvoiceResponse.java",
    "service/InvoiceService.java": "invoice/service/InvoiceService.java",
    "service/impl/InvoiceServiceImpl.java": "invoice/service/InvoiceServiceImpl.java",
    "service/impl/InvoiceMapper.java": "invoice/service/InvoiceMapper.java",
    # health
    "controller/HealthController.java": "health/controller/HealthController.java",
    "dto/response/HealthResponse.java": "health/dto/HealthResponse.java",
    "service/HealthService.java": "health/service/HealthService.java",
    "service/impl/HealthServiceImpl.java": "health/service/HealthServiceImpl.java",
}

IMPORT_REPLACEMENTS: list[tuple[str, str]] = [
    ("com.movieticket.booking.enums.", "com.movieticket.booking.commonutil.enums."),
    ("com.movieticket.booking.constant.", "com.movieticket.booking.commonutil.constant."),
    ("com.movieticket.booking.exception.", "com.movieticket.booking.commonutil.exception."),
    ("com.movieticket.booking.handler.", "com.movieticket.booking.commonutil.handler."),
    ("com.movieticket.booking.entity.BaseEntity", "com.movieticket.booking.commonutil.entity.BaseEntity"),
    ("com.movieticket.booking.dto.response.ErrorResponse", "com.movieticket.booking.commonutil.dto.ErrorResponse"),
    # movies
    ("com.movieticket.booking.controller.MovieController", "com.movieticket.booking.movies.controller.MovieController"),
    ("com.movieticket.booking.dto.response.MovieResponse", "com.movieticket.booking.movies.dto.MovieResponse"),
    ("com.movieticket.booking.entity.Movie", "com.movieticket.booking.movies.entity.Movie"),
    ("com.movieticket.booking.dao.MovieDao", "com.movieticket.booking.movies.dao.MovieDao"),
    ("com.movieticket.booking.service.MovieService", "com.movieticket.booking.movies.service.MovieService"),
    ("com.movieticket.booking.service.impl.MovieServiceImpl", "com.movieticket.booking.movies.service.MovieServiceImpl"),
    # shows
    ("com.movieticket.booking.controller.ShowController", "com.movieticket.booking.shows.controller.ShowController"),
    ("com.movieticket.booking.dto.response.ShowResponse", "com.movieticket.booking.shows.dto.ShowResponse"),
    ("com.movieticket.booking.entity.Show", "com.movieticket.booking.shows.entity.Show"),
    ("com.movieticket.booking.dao.ShowDao", "com.movieticket.booking.shows.dao.ShowDao"),
    ("com.movieticket.booking.service.ShowService", "com.movieticket.booking.shows.service.ShowService"),
    ("com.movieticket.booking.service.impl.ShowServiceImpl", "com.movieticket.booking.shows.service.ShowServiceImpl"),
    # theaters
    ("com.movieticket.booking.entity.Theater", "com.movieticket.booking.theaters.entity.Theater"),
    ("com.movieticket.booking.dao.TheaterDao", "com.movieticket.booking.theaters.dao.TheaterDao"),
    # seats
    ("com.movieticket.booking.dto.response.ShowSeatResponse", "com.movieticket.booking.seats.dto.ShowSeatResponse"),
    ("com.movieticket.booking.entity.Seat", "com.movieticket.booking.seats.entity.Seat"),
    ("com.movieticket.booking.entity.ShowSeat", "com.movieticket.booking.seats.entity.ShowSeat"),
    ("com.movieticket.booking.dao.SeatDao", "com.movieticket.booking.seats.dao.SeatDao"),
    ("com.movieticket.booking.dao.ShowSeatDao", "com.movieticket.booking.seats.dao.ShowSeatDao"),
    ("com.movieticket.booking.service.ShowSeatService", "com.movieticket.booking.seats.service.ShowSeatService"),
    ("com.movieticket.booking.service.impl.ShowSeatServiceImpl", "com.movieticket.booking.seats.service.ShowSeatServiceImpl"),
    # bookings
    ("com.movieticket.booking.controller.BookingController", "com.movieticket.booking.bookings.controller.BookingController"),
    ("com.movieticket.booking.dto.request.BookingRequest", "com.movieticket.booking.bookings.dto.BookingRequest"),
    ("com.movieticket.booking.dto.response.BookingResponse", "com.movieticket.booking.bookings.dto.BookingResponse"),
    ("com.movieticket.booking.dto.response.CancelBookingResponse", "com.movieticket.booking.bookings.dto.CancelBookingResponse"),
    ("com.movieticket.booking.dto.response.UserBookingSummaryResponse", "com.movieticket.booking.bookings.dto.UserBookingSummaryResponse"),
    ("com.movieticket.booking.dto.response.UserBookingsResponse", "com.movieticket.booking.bookings.dto.UserBookingsResponse"),
    ("com.movieticket.booking.entity.Booking", "com.movieticket.booking.bookings.entity.Booking"),
    ("com.movieticket.booking.entity.BookingSeat", "com.movieticket.booking.bookings.entity.BookingSeat"),
    ("com.movieticket.booking.entity.SagaStepLog", "com.movieticket.booking.bookings.entity.SagaStepLog"),
    ("com.movieticket.booking.dao.BookingDao", "com.movieticket.booking.bookings.dao.BookingDao"),
    ("com.movieticket.booking.dao.BookingSeatDao", "com.movieticket.booking.bookings.dao.BookingSeatDao"),
    ("com.movieticket.booking.dao.SagaStepLogDao", "com.movieticket.booking.bookings.dao.SagaStepLogDao"),
    ("com.movieticket.booking.service.BookingService", "com.movieticket.booking.bookings.service.BookingService"),
    ("com.movieticket.booking.service.impl.BookingServiceImpl", "com.movieticket.booking.bookings.service.BookingServiceImpl"),
    ("com.movieticket.booking.service.BookingCancellationService", "com.movieticket.booking.bookings.service.BookingCancellationService"),
    ("com.movieticket.booking.service.impl.BookingCancellationServiceImpl", "com.movieticket.booking.bookings.service.BookingCancellationServiceImpl"),
    ("com.movieticket.booking.service.UserBookingQueryService", "com.movieticket.booking.bookings.service.UserBookingQueryService"),
    ("com.movieticket.booking.service.impl.UserBookingQueryServiceImpl", "com.movieticket.booking.bookings.service.UserBookingQueryServiceImpl"),
    ("com.movieticket.booking.service.IdempotentBookingLookup", "com.movieticket.booking.bookings.service.IdempotentBookingLookup"),
    ("com.movieticket.booking.service.impl.IdempotentBookingLookupImpl", "com.movieticket.booking.bookings.service.IdempotentBookingLookupImpl"),
    ("com.movieticket.booking.service.impl.BookingMapper", "com.movieticket.booking.bookings.service.BookingMapper"),
    ("com.movieticket.booking.service.impl.BookingPricingMapper", "com.movieticket.booking.bookings.service.BookingPricingMapper"),
    ("com.movieticket.booking.service.impl.BookingSagaTransactionService", "com.movieticket.booking.bookings.service.BookingSagaTransactionService"),
    ("com.movieticket.booking.service.SagaStepLogService", "com.movieticket.booking.bookings.service.SagaStepLogService"),
    ("com.movieticket.booking.service.impl.SagaStepLogServiceImpl", "com.movieticket.booking.bookings.service.SagaStepLogServiceImpl"),
    ("com.movieticket.booking.application.facade.BookingFacade", "com.movieticket.booking.bookings.facade.BookingFacade"),
    ("com.movieticket.booking.application.saga.BookingSagaOrchestrator", "com.movieticket.booking.bookings.saga.BookingSagaOrchestrator"),
    ("com.movieticket.booking.application.saga.SagaContext", "com.movieticket.booking.bookings.saga.SagaContext"),
    ("com.movieticket.booking.application.saga.SagaStep", "com.movieticket.booking.bookings.saga.SagaStep"),
    ("com.movieticket.booking.application.saga.step.", "com.movieticket.booking.bookings.saga.step."),
    ("com.movieticket.booking.config.BookingProperties", "com.movieticket.booking.bookings.config.BookingProperties"),
    # discounts
    ("com.movieticket.booking.entity.DiscountCode", "com.movieticket.booking.discounts.entity.DiscountCode"),
    ("com.movieticket.booking.dao.DiscountCodeDao", "com.movieticket.booking.discounts.dao.DiscountCodeDao"),
    ("com.movieticket.booking.service.DiscountCodeService", "com.movieticket.booking.discounts.service.DiscountCodeService"),
    ("com.movieticket.booking.service.impl.DiscountCodeServiceImpl", "com.movieticket.booking.discounts.service.DiscountCodeServiceImpl"),
    ("com.movieticket.booking.service.discount.DiscountCalculationContext", "com.movieticket.booking.discounts.service.DiscountCalculationContext"),
    # pricing
    ("com.movieticket.booking.dto.response.PriceBreakdown", "com.movieticket.booking.pricing.dto.PriceBreakdown"),
    ("com.movieticket.booking.config.PricingProperties", "com.movieticket.booking.pricing.config.PricingProperties"),
    ("com.movieticket.booking.service.PricingService", "com.movieticket.booking.pricing.service.PricingService"),
    ("com.movieticket.booking.service.impl.PricingServiceImpl", "com.movieticket.booking.pricing.service.PricingServiceImpl"),
    # payment
    ("com.movieticket.booking.entity.Payment", "com.movieticket.booking.payment.entity.Payment"),
    ("com.movieticket.booking.dao.PaymentDao", "com.movieticket.booking.payment.dao.PaymentDao"),
    ("com.movieticket.booking.service.PaymentService", "com.movieticket.booking.payment.service.PaymentService"),
    ("com.movieticket.booking.service.impl.PaymentServiceImpl", "com.movieticket.booking.payment.service.PaymentServiceImpl"),
    ("com.movieticket.booking.application.payment.", "com.movieticket.booking.payment.gateway."),
    # invoice
    ("com.movieticket.booking.entity.Invoice", "com.movieticket.booking.invoice.entity.Invoice"),
    ("com.movieticket.booking.dao.InvoiceDao", "com.movieticket.booking.invoice.dao.InvoiceDao"),
    ("com.movieticket.booking.dto.response.InvoiceResponse", "com.movieticket.booking.invoice.dto.InvoiceResponse"),
    ("com.movieticket.booking.service.InvoiceService", "com.movieticket.booking.invoice.service.InvoiceService"),
    ("com.movieticket.booking.service.impl.InvoiceServiceImpl", "com.movieticket.booking.invoice.service.InvoiceServiceImpl"),
    ("com.movieticket.booking.service.impl.InvoiceMapper", "com.movieticket.booking.invoice.service.InvoiceMapper"),
    # health
    ("com.movieticket.booking.controller.HealthController", "com.movieticket.booking.health.controller.HealthController"),
    ("com.movieticket.booking.dto.response.HealthResponse", "com.movieticket.booking.health.dto.HealthResponse"),
    ("com.movieticket.booking.service.HealthService", "com.movieticket.booking.health.service.HealthService"),
    ("com.movieticket.booking.service.impl.HealthServiceImpl", "com.movieticket.booking.health.service.HealthServiceImpl"),
]

PACKAGE_PATTERN = re.compile(r"^package\s+([\w.]+);\s*$", re.MULTILINE)


def package_for_path(rel: str) -> str:
    parts = Path(rel).with_suffix("").parts
    return "com.movieticket.booking." + ".".join(parts[:-1])


def move_files(base: Path) -> None:
    for old_rel, new_rel in MOVES.items():
        src = base / old_rel
        dst = base / new_rel
        if not src.exists():
            raise FileNotFoundError(f"Missing source: {src}")
        dst.parent.mkdir(parents=True, exist_ok=True)
        shutil.move(str(src), str(dst))


def update_package_declaration(content: str, new_package: str) -> str:
    if not PACKAGE_PATTERN.search(content):
        raise ValueError(f"No package declaration found for {new_package}")
    return PACKAGE_PATTERN.sub(f"package {new_package};", content, count=1)


def apply_import_replacements(content: str) -> str:
    for old, new in IMPORT_REPLACEMENTS:
        content = content.replace(old, new)
    return content


def process_moved_files(base: Path) -> None:
    for new_rel in MOVES.values():
        path = base / new_rel
        pkg = package_for_path(new_rel)
        text = path.read_text(encoding="utf-8")
        text = update_package_declaration(text, pkg)
        path.write_text(text, encoding="utf-8")


def process_all_java_files(base: Path) -> None:
    for path in base.rglob("*.java"):
        text = path.read_text(encoding="utf-8")
        updated = apply_import_replacements(text)
        if updated != text:
            path.write_text(updated, encoding="utf-8")


def remove_empty_dirs(base: Path) -> None:
    for path in sorted(base.rglob("*"), reverse=True):
        if path.is_dir() and not any(path.iterdir()):
            path.rmdir()


def main() -> None:
    move_files(MAIN)
    process_moved_files(MAIN)
    process_all_java_files(MAIN)
    process_all_java_files(TEST)
    remove_empty_dirs(MAIN)
    print("Refactor complete.")


if __name__ == "__main__":
    main()

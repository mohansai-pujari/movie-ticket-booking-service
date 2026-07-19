package com.movieticket.booking.bookings.workflow;

import com.movieticket.booking.commonutil.exception.BookingException;
import com.movieticket.booking.commonutil.exception.BookingWorkflowException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

@Component
public class BookingWorkflowRunner {

    private static final Logger log = LoggerFactory.getLogger(BookingWorkflowRunner.class);

    private final List<BookingWorkflowStep> steps;

    public BookingWorkflowRunner(List<BookingWorkflowStep> steps) {
        this.steps = steps;
    }

    public void execute(BookingWorkflowContext context) {
        Deque<BookingWorkflowStep> completed = new ArrayDeque<>();
        try {
            for (BookingWorkflowStep step : steps) {
                log.debug("Workflow step started workflowId={} step={}", context.getWorkflowId(), step.getName());
                step.execute(context);
                completed.push(step);
                log.debug("Workflow step completed workflowId={} step={}", context.getWorkflowId(), step.getName());
            }
        } catch (BookingException ex) {
            log.warn("Workflow business failure workflowId={} step={}: {}",
                    context.getWorkflowId(), peekStepName(completed), ex.getMessage());
            compensate(context, completed);
            throw ex;
        } catch (Exception ex) {
            log.error("Workflow unexpected failure workflowId={} step={}: {}",
                    context.getWorkflowId(), peekStepName(completed), ex.getMessage(), ex);
            compensate(context, completed);
            throw new BookingWorkflowException("Booking workflow failed", ex);
        }
    }

    private void compensate(BookingWorkflowContext context, Deque<BookingWorkflowStep> completed) {
        while (!completed.isEmpty()) {
            BookingWorkflowStep step = completed.pop();
            log.warn("Workflow compensating workflowId={} step={}", context.getWorkflowId(), step.getName());
            try {
                step.compensate(context);
            } catch (Exception ex) {
                log.error("Workflow compensation failed workflowId={} step={}: {}",
                        context.getWorkflowId(), step.getName(), ex.getMessage(), ex);
            }
        }
    }

    private String peekStepName(Deque<BookingWorkflowStep> completed) {
        return completed.peek() != null ? completed.peek().getName() : "none";
    }
}

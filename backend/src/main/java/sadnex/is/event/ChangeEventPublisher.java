package sadnex.is.event;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class ChangeEventPublisher {
    private final ApplicationEventPublisher publisher;

    public ChangeEventPublisher(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    public void publish(ChangeEvent event) {
        publisher.publishEvent(event);
    }
}

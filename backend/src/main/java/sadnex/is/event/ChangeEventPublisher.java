package sadnex.is.event;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.Collection;

@Component
public class ChangeEventPublisher {
    private final ApplicationEventPublisher publisher;

    public ChangeEventPublisher(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    public void created(EntityType entity, Number id) {
        publish(entity, ChangeAction.CREATED, id);
    }

    public void updated(EntityType entity, Number id) {
        publish(entity, ChangeAction.UPDATED, id);
    }

    public void deleted(EntityType entity, Number id) {
        publish(entity, ChangeAction.DELETED, id);
    }

    public void deleted(EntityType entity, Collection<? extends Number> ids) {
        ids.forEach(id -> deleted(entity, id));
    }

    private void publish(EntityType entity, ChangeAction action, Number id) {
        publisher.publishEvent(new ChangeEvent(entity, action, id.longValue()));
    }
}

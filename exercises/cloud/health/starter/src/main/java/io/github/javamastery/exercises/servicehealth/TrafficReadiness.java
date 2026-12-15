package io.github.javamastery.exercises.servicehealth;

import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class TrafficReadiness {
    private final ApplicationContext context;

    public TrafficReadiness(ApplicationContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    public void refuseTraffic() {
        throw new UnsupportedOperationException("练习：通过可用性事件切换为拒绝流量，不改变存活状态");
    }

    public void acceptTraffic() {
        throw new UnsupportedOperationException("练习：通过可用性事件恢复接受流量");
    }
}

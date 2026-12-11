package br.com.fantasylab.domain.port.in;

import br.com.fantasylab.domain.enums.SimulationSpeed;

import java.util.List;

public interface SimulationUseCase {
    Views.ExecutionView start(SimulationSpeed speed, String startedBy);
    Views.ExecutionView resume(Long executionId, SimulationSpeed speed);
    Views.LiveStateView liveState(Long userId);
    List<Views.ExecutionView> executions();
    Views.ExecutionView execution(Long executionId);
    List<Views.SimulationErrorView> errors();
}

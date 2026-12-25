package porcia.comum;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.config.MeterFilter;
import io.micrometer.core.instrument.distribution.DistributionStatisticConfig;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import java.time.Duration;

/** Faixas de tempo das respostas HTTP, escolhidas em volta das metas: 150 ms na vitrine e 400 ms no checkout. */
class Histogramas {

    private static final double[] FAIXAS = {nanos(10), nanos(25), nanos(50), nanos(100), nanos(150), nanos(250), nanos(400),
            nanos(800), nanos(1500), nanos(5000)};

    @Produces
    @Singleton
    MeterFilter tempos() {
        return new MeterFilter() {
            @Override
            public DistributionStatisticConfig configure(Meter.Id id, DistributionStatisticConfig atual) {
                return id.getName().startsWith("http.server.requests")
                        ? DistributionStatisticConfig.builder().serviceLevelObjectives(FAIXAS).build().merge(atual) : atual;
            }
        };
    }

    private static double nanos(long milissegundos) {
        return Duration.ofMillis(milissegundos).toNanos();
    }
}

package com.coldwatch.backend.service;

import com.coldwatch.backend.model.Usuario;
import com.google.firebase.messaging.FirebaseMessaging;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import static org.assertj.core.api.Assertions.assertThat;

class NotificacionServiceTest {

    private static final Usuario ANA = new Usuario("uid-ana", "ana@coldsense.com");
    private static final Usuario BETO = new Usuario("uid-beto", "beto@coldsense.com");

    private NotificacionService service;

    @BeforeEach
    void setUp() {
        service = new NotificacionService(
                new StaticListableBeanFactory().getBeanProvider(FirebaseMessaging.class));
    }

    @Test
    void cadaCelularEsDelUsuarioQueLoRegistro() {
        service.registrarCelular("celular-ana", ANA);
        service.registrarCelular("celular-beto", BETO);

        assertThat(service.celularesDe(ANA)).isEqualTo(1);
        assertThat(service.celularesDe(BETO)).isEqualTo(1);
        assertThat(service.estado(ANA).celulares()).isEqualTo(1);
        assertThat(service.estadoGeneral().celulares()).isEqualTo(2);
    }

    @Test
    void siEnElCelularEntraOtroUsuarioPasaASerDeEse() {
        service.registrarCelular("celular", ANA);
        service.registrarCelular("celular", BETO);

        assertThat(service.celularesDe(ANA)).isZero();
        assertThat(service.celularesDe(BETO)).isEqualTo(1);
    }

    @Test
    void soloElDuenoDaDeBajaSuCelular() {
        service.registrarCelular("celular-ana", ANA);

        service.darDeBaja("celular-ana", BETO);
        assertThat(service.celularesDe(ANA)).isEqualTo(1);

        service.darDeBaja("celular-ana", ANA);
        assertThat(service.celularesDe(ANA)).isZero();
    }
}

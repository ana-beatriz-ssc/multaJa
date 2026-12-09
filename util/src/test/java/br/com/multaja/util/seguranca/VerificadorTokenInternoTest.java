package br.com.multaja.util.seguranca;

import br.com.multaja.api.CabecalhosInternos;
import br.com.multaja.util.excecao.AcessoNegadoException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VerificadorTokenInternoTest {

    private static final String TOKEN = "token-interno-de-teste";

    private final VerificadorTokenInterno verificador = new VerificadorTokenInterno(TOKEN);

    @Test
    void devePermitirEndpointInternoComTokenCorreto() throws Exception {
        MockHttpServletRequest requisicao = new MockHttpServletRequest();
        requisicao.addHeader(CabecalhosInternos.TOKEN, TOKEN);

        assertThat(verificador.preHandle(requisicao, new MockHttpServletResponse(), metodo("interno"))).isTrue();
    }

    @Test
    void deveNegarEndpointInternoSemToken() throws Exception {
        MockHttpServletRequest requisicao = new MockHttpServletRequest();

        assertThatThrownBy(() -> verificador.preHandle(requisicao, new MockHttpServletResponse(), metodo("interno")))
                .isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void deveNegarEndpointInternoComTokenErrado() throws Exception {
        MockHttpServletRequest requisicao = new MockHttpServletRequest();
        requisicao.addHeader(CabecalhosInternos.TOKEN, "token-forjado");

        assertThatThrownBy(() -> verificador.preHandle(requisicao, new MockHttpServletResponse(), metodo("interno")))
                .isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void naoDeveExigirTokenEmEndpointPublico() throws Exception {
        MockHttpServletRequest requisicao = new MockHttpServletRequest();

        assertThat(verificador.preHandle(requisicao, new MockHttpServletResponse(), metodo("publico"))).isTrue();
    }

    @Test
    void naoDeveIniciarSemTokenConfigurado() {
        assertThatThrownBy(() -> new VerificadorTokenInterno(" "))
                .isInstanceOf(IllegalStateException.class);
    }

    private HandlerMethod metodo(String nome) throws NoSuchMethodException {
        return new HandlerMethod(new ControllerExemplo(), ControllerExemplo.class.getMethod(nome));
    }

    static class ControllerExemplo {

        @UsoInterno
        public void interno() {
        }

        public void publico() {
        }
    }
}

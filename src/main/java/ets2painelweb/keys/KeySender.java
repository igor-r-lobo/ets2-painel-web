package ets2painelweb.keys;

/** Quem de fato aperta a tecla e diz qual programa esta em primeiro plano (trocavel nos testes). */
public interface KeySender {

    /** Pressiona e solta a tecla (scancode), segurando-a por pressMs. */
    void press(int scancode, int pressMs, int releaseMs);

    /** Nome do processo dono da janela em primeiro plano (minusculas, sem .exe), ou null. */
    String foregroundProcess();
}

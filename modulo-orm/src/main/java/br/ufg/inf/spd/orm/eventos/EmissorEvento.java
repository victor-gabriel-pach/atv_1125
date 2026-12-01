package br.ufg.inf.spd.orm.eventos;

@FunctionalInterface
public interface EmissorEvento {
    void emitir(EventoDominio evento);
}

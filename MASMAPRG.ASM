DEMO    START   0
        CLEAR   A               ; zera o acumulador (formato 2)
LACO    LDA     CONT            ; A = contador
        COMP    LIMITE          ; compara o contador com o limite
        JGT     FIM             ; se contador > limite, termina
        LDA     TOTAL
        ADD     CONT
        STA     TOTAL
        LDA     CONT
        ADD     #1
        STA     CONT
        J       LACO            ; repete o laco
FIM     LDA     TOTAL           ; A = resultado final
        RSUB                    ; fim do programa
TOTAL   WORD    0
CONT    WORD    1
LIMITE  WORD    5
        END     DEMO

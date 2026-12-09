

; macro 1: soma ORIGEM em DESTINO
SOMAR   MACRO   &ORIGEM,&DESTINO
        LDA     &DESTINO
        ADD     &ORIGEM
        STA     &DESTINO
        MEND

; macro 2: soma 1 na variavel
INCR    MACRO   &VAR
        LDA     &VAR
        ADD     #1
        STA     &VAR
        MEND

; programa principal
DEMO    START   0
        CLEAR   A               ; zera o acumulador (formato 2)
LACO    LDA     CONT            ; A = contador
        COMP    LIMITE          ; compara o contador com o limite
        JGT     FIM             ; se contador > limite, termina
        SOMAR   CONT,TOTAL      ; TOTAL = TOTAL + CONT (macro)
        INCR    CONT            ; CONT = CONT + 1 (macro)
        J       LACO            ; repete o laco
FIM     LDA     TOTAL           ; A = resultado final
        RSUB                    ; fim do programa
TOTAL   WORD    0
CONT    WORD    1
LIMITE  WORD    5
        END     DEMO
package interfacegrafica;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTabbedPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.Color;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.filechooser.FileNameExtensionFilter;
import ligador.Carregador;
import ligador.EscritorLigado;
import ligador.ValidadorSemantico;
import maquinavirtual.Executor;
import maquinavirtual.Memoria;
import maquinavirtual.Registradores;
import montador.LeitorFonte;
import montador.ModuloObjeto;
import montador.TabelaSimbolos;
import processadormacros.ProcessadorMacros;

public class InterfaceIntegrada extends JFrame {

    private static final String ARQUIVO_MACROS = "MASMAPRG.ASM";
    private static final String ARQUIVO_OBJETO = "montado.obj";
    private static final String ARQUIVO_LIGADO = "ligado.obj";
    private static final int LIMITE_PASSOS = 100000;
    private static final int MAX_LINHAS_MEMORIA = 64;

    private JTextField campoArquivo;
    private JTextField campoProgaddr;
    private JComboBox<String> comboModo;
    private DefaultListModel<String> modeloObjetos;
    private JList<String> listaObjetos;
    private JTextArea areaLog;
    private JTextArea areaFonte;
    private JTextArea areaMacros;
    private JTextArea areaObjeto;
    private JTextArea areaLigado;
    private JTabbedPane abas;
    private DefaultTableModel modeloSimbolos;

    private JTextArea areaRegistradores;
    private JTextArea areaMemoria;
    private JButton botaoPasso;
    private JButton botaoTudo;

    //guarda qual .asm já passou pelo processador de macros
    private String origemMacros = null;

    //resultado do ligador, usado pelo carregador
    private ligador.Passo2.ResultadoLigacao resultado = null;
    private boolean relocacaoAplicada = false;
    private int fimPrograma = 0;

    //máquina virtual criada pelo carregador
    private Memoria memoria = null;
    private Registradores regs = null;
    private Executor executor = null;
    private int inicioMemoria = 0;
    private int fimMemoria = 0;

    public InterfaceIntegrada() {
        setTitle("Simulador SIC/XE - Macros, Montador, Ligador, Carregador e Máquina Virtual");
        setSize(1380, 800);
        setMinimumSize(new Dimension(1000, 650));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        add(criarTopo(), BorderLayout.NORTH);
        add(criarPainelObjetos(), BorderLayout.WEST);
        add(criarPainelSaidas(), BorderLayout.CENTER);
        add(criarPainelMaquina(), BorderLayout.EAST);

        atualizarMaquina();
    }

    //------------------------------ montagem da janela ------------------------------

    private JPanel criarTopo() {
        campoArquivo = new JTextField(35);
        campoArquivo.setEditable(false);
        JButton botaoProcurar = new JButton("Procurar...");
        botaoProcurar.addActionListener(e -> escolherArquivoFonte());

        JPanel linhaArquivo = new JPanel(new FlowLayout(FlowLayout.LEFT));
        linhaArquivo.add(new JLabel("Arquivo fonte (.asm):"));
        linhaArquivo.add(campoArquivo);
        linhaArquivo.add(botaoProcurar);
        JButton demo = new JButton("Abrir demonstração");
        demo.addActionListener(e -> selecionarFonte(new File("demo_integrado.asm").getAbsolutePath()));
        linhaArquivo.add(demo);

        JButton botaoMacros = criarBotao("1. Processar Macros");
        botaoMacros.addActionListener(e -> processarMacros());
        JButton botaoMontar = criarBotao("2. Montar");
        botaoMontar.addActionListener(e -> montar());
        JButton botaoLigar = criarBotao("3. Ligar");
        botaoLigar.addActionListener(e -> ligar());
        JButton botaoCarregar = criarBotao("4. Carregar");
        botaoCarregar.addActionListener(e -> carregar());
        JButton botaoLimpar = new JButton("Limpar Tudo");
        botaoLimpar.addActionListener(e -> limparTudo());

        JPanel linhaEtapas = new JPanel(new FlowLayout(FlowLayout.LEFT));
        linhaEtapas.add(botaoMacros);
        linhaEtapas.add(botaoMontar);
        linhaEtapas.add(botaoLigar);
        linhaEtapas.add(botaoCarregar);
        linhaEtapas.add(botaoLimpar);

        campoProgaddr = new JTextField("0", 8);
        comboModo = new JComboBox<>(new String[] { "Ligador-Relocador", "Ligador + Carregador" });

        JPanel linhaOpcoes = new JPanel(new FlowLayout(FlowLayout.LEFT));
        linhaOpcoes.add(new JLabel("PROGADDR (hex):"));
        linhaOpcoes.add(campoProgaddr);
        linhaOpcoes.add(new JLabel("Modo do Ligador:"));
        linhaOpcoes.add(comboModo);

        JPanel topo = new JPanel(new GridLayout(3, 1));
        topo.add(linhaArquivo);
        topo.add(linhaEtapas);
        topo.add(linhaOpcoes);
        return topo;
    }

    private JPanel criarPainelObjetos() {
        modeloObjetos = new DefaultListModel<>();
        listaObjetos = new JList<>(modeloObjetos);

        JButton botaoAdicionar = new JButton("Adicionar .obj");
        botaoAdicionar.addActionListener(e -> adicionarObjeto());
        JButton botaoRemover = new JButton("Remover selecionado");
        botaoRemover.addActionListener(e -> {
            int indice = listaObjetos.getSelectedIndex();
            if (indice >= 0) {
                modeloObjetos.remove(indice);
                invalidarLigacao();
            }
        });

        JPanel botoes = new JPanel(new GridLayout(2, 1, 0, 4));
        botoes.add(botaoAdicionar);
        botoes.add(botaoRemover);

        JPanel painel = new JPanel(new BorderLayout(0, 8));
        painel.setBorder(BorderFactory.createTitledBorder("Objetos para o Ligador"));
        painel.setPreferredSize(new Dimension(220, 0));
        painel.add(new JScrollPane(listaObjetos), BorderLayout.CENTER);
        painel.add(botoes, BorderLayout.SOUTH);
        return painel;
    }

    private JPanel criarPainelSaidas() {
        areaLog = criarArea();


        areaFonte = criarArea();
        areaMacros = criarArea();
        areaObjeto = criarArea();
        areaLigado = criarArea();
        modeloSimbolos = new DefaultTableModel(new String[]{"Símbolo", "Endereço (hex)", "Decimal"}, 0) {
            @Override public boolean isCellEditable(int linha, int coluna) { return false; }
        };
        abas = new JTabbedPane();
        abas.addTab("Fonte", new JScrollPane(areaFonte));
        abas.addTab("Macros", new JScrollPane(areaMacros));
        abas.addTab("Tabela de símbolos", new JScrollPane(new JTable(modeloSimbolos)));
        abas.addTab("Objeto", new JScrollPane(areaObjeto));
        abas.addTab("Ligado", new JScrollPane(areaLigado));
        JScrollPane rolagemLog = new JScrollPane(areaLog);
        rolagemLog.setBorder(BorderFactory.createTitledBorder("Log das etapas"));
        JSplitPane divisao = new JSplitPane(JSplitPane.VERTICAL_SPLIT, abas, rolagemLog);
        divisao.setResizeWeight(0.68);
        JPanel painel = new JPanel(new BorderLayout());
        painel.add(divisao);
        return painel;
    }

    private JPanel criarPainelMaquina() {
        areaRegistradores = criarArea();
        areaRegistradores.setFont(new Font("Monospaced", Font.BOLD, 14));
        areaRegistradores.setRows(10);
        areaMemoria = criarArea();

        JScrollPane rolagemRegistradores = new JScrollPane(areaRegistradores);
        rolagemRegistradores.setBorder(BorderFactory.createTitledBorder("Registradores"));
        JScrollPane rolagemMemoria = new JScrollPane(areaMemoria);
        rolagemMemoria.setBorder(BorderFactory.createTitledBorder("Memória (> marca a linha do PC)"));

        botaoPasso = new JButton("Próximo Passo");
        botaoPasso.setEnabled(false);
        botaoPasso.addActionListener(e -> proximoPasso());
        botaoTudo = new JButton("Executar Tudo");
        botaoTudo.setEnabled(false);
        botaoTudo.addActionListener(e -> executarTudo());

        JPanel botoes = new JPanel(new GridLayout(1, 2, 8, 0));
        botoes.add(botaoPasso);
        botoes.add(botaoTudo);

        JPanel centro = new JPanel(new BorderLayout(0, 8));
        centro.add(rolagemRegistradores, BorderLayout.NORTH);
        centro.add(rolagemMemoria, BorderLayout.CENTER);

        JPanel painel = new JPanel(new BorderLayout(0, 8));
        painel.setBorder(BorderFactory.createTitledBorder("5. Máquina Virtual"));
        painel.setPreferredSize(new Dimension(390, 0));
        painel.add(centro, BorderLayout.CENTER);
        painel.add(botoes, BorderLayout.SOUTH);
        return painel;
    }

    private JButton criarBotao(String texto) {
        JButton botao = new JButton(texto);
        botao.setFont(new Font("Arial", Font.BOLD, 13));
        return botao;
    }

    private JTextArea criarArea() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 13));
        area.setBackground(new Color(248, 250, 252));
        area.setForeground(new Color(30, 41, 59));
        return area;
    }

    //------------------------------ etapas ------------------------------

    private void processarMacros() {
        escrever("=== 1. Processador de Macros ===");
        String entrada = campoArquivo.getText().trim();
        if (entrada.isEmpty()) {
            escrever("Escolha um arquivo .asm primeiro.");
            return;
        }

        origemMacros = null;
        areaObjeto.setText("");
        modeloSimbolos.setRowCount(0);
        modeloObjetos.removeElement(new File(ARQUIVO_OBJETO).getAbsolutePath());
        areaMacros.setText("");
        invalidarLigacao();
        //o processador de macros imprime o resultado no console, então captura a saída
        String saida = capturar(() -> ProcessadorMacros.processar(entrada, ARQUIVO_MACROS));
        escrever(saida);
        if (saida.startsWith("Erro")) {
            return;
        }
        origemMacros = entrada;
        mostrarArquivo(ARQUIVO_MACROS);
    }

    private void montar() {
        escrever("=== 2. Montador ===");
        String fonte = campoArquivo.getText().trim();
        if (fonte.isEmpty()) {
            escrever("Escolha um arquivo .asm primeiro.");
            return;
        }

        String nome = nomeDoModulo(fonte);
        if (fonte.equals(origemMacros)) {
            fonte = ARQUIVO_MACROS;
            escrever("Usando a saída do Processador de Macros (" + ARQUIVO_MACROS + ").");
        } else {
            escrever("Montando direto do arquivo escolhido (macros não processadas).");
        }

        invalidarLigacao();
        areaObjeto.setText("");
        modeloSimbolos.setRowCount(0);
        modeloObjetos.removeElement(new File(ARQUIVO_OBJETO).getAbsolutePath());
        LeitorFonte leitor = new LeitorFonte();
        try {
            leitor.abrir(fonte);
            TabelaSimbolos tabela = new TabelaSimbolos();

            int[] limites = montador.Passo1.executar(leitor, tabela);
            escrever("Passo 1: " + tabela.tamanho() + " símbolo(s), início em " + hex(limites[0])
                    + ", fim em " + hex(limites[1]) + ".");

            modeloSimbolos.setRowCount(0);
            tabela.listar().forEach((simbolo, valor) -> modeloSimbolos.addRow(new Object[]{simbolo, hex(valor), valor}));
            ModuloObjeto modulo = montador.Passo2.executar(leitor, tabela, limites[0]);
            escrever("Passo 2: código de máquina gerado, entrada em " + hex(modulo.getEnderecoInicial()) + ".");

            gravarObjeto(modulo, limites, nome);
            escrever("Atenção: o montador gera H/T/E; referências absolutas relocáveis e externas ainda não geram registros M/D/R.");

            //deixa o objeto pronto para o ligador, com PROGADDR igual ao START
            String caminhoObjeto = new File(ARQUIVO_OBJETO).getAbsolutePath();
            if (!modeloObjetos.contains(caminhoObjeto)) {
                modeloObjetos.addElement(caminhoObjeto);
            }
            campoProgaddr.setText(Integer.toHexString(limites[0]).toUpperCase());
            escrever("Objeto gravado em " + ARQUIVO_OBJETO + " e adicionado à lista do Ligador.");
            mostrarArquivo(ARQUIVO_OBJETO);
        } catch (RuntimeException | IOException e) {
            mostrarErro(e);
        } finally {
            leitor.fechar();
        }
    }

    //converte o módulo do montador para registros H, T e E, que é o formato lido pelo ligador
    private void gravarObjeto(ModuloObjeto modulo, int[] limites, String nome) throws IOException {
        int inicio = limites[0];
        int fim = Math.max(modulo.getEnderecoFinal(), limites[1]);
        int tamanho = fim - inicio;

        Memoria temporaria = new Memoria();
        modulo.carregar(temporaria);

        List<String> linhas = new ArrayList<>();
        linhas.add(String.format("H%-6s%06X%06X", nome, 0, tamanho));

        //endereços dos registros T são relativos ao início da seção
        for (int pos = 0; pos < tamanho; pos += 30) {
            int quantidade = Math.min(30, tamanho - pos);
            StringBuilder bytes = new StringBuilder();
            for (int i = 0; i < quantidade; i++) {
                bytes.append(String.format("%02X", temporaria.getByte(inicio + pos + i)));
            }
            linhas.add(String.format("T%06X%02X%s", pos, quantidade, bytes));
        }

        linhas.add(String.format("E%06X", modulo.getEnderecoInicial() - inicio));
        Files.write(Paths.get(ARQUIVO_OBJETO), linhas);
    }

    private void ligar() {
        escrever("=== 3. Ligador ===");
        invalidarLigacao();
        try {
            List<String> arquivos = new ArrayList<>();
            for (int i = 0; i < modeloObjetos.size(); i++) {
                arquivos.add(modeloObjetos.get(i));
            }
            if (arquivos.isEmpty()) {
                escrever("Nenhum objeto na lista. Use o Montador ou o botão Adicionar .obj.");
                return;
            }

            int progaddr = lerProgaddr();
            boolean relocador = comboModo.getSelectedIndex() == 0;

            escrever(capturar(() -> ValidadorSemantico.validar(arquivos, progaddr)));

            int[] limites = ligador.Passo1.executar(arquivos, progaddr);
            escrever("Passo 1: tabela de símbolos globais pronta, programa de " + hex(limites[0])
                    + " até " + hex(limites[1]) + ".");

            resultado = ligador.Passo2.executar(arquivos, progaddr, relocador);
            relocacaoAplicada = false;
            fimPrograma = limites[1];
            escrever("Passo 2: " + resultado.memoriaLigada.size() + " byte(s) ligados, entrada em "
                    + hex(resultado.enderecoExecucao) + ", " + resultado.modificacoesPendentes.size()
                    + " relocação(ões) pendente(s) para o carregador.");

            EscritorLigado.escrever(resultado, ARQUIVO_LIGADO);
            escrever("Arquivo ligado gravado em " + ARQUIVO_LIGADO + ".");
            mostrarArquivo(ARQUIVO_LIGADO);
        } catch (RuntimeException | IOException e) {
            resultado = null;
            mostrarErro(e);
        }
    }

    private void carregar() {
        escrever("=== 4. Carregador ===");
        botaoPasso.setEnabled(false);
        botaoTudo.setEnabled(false);
        if (resultado == null) {
            escrever("Execute o Ligador antes de carregar.");
            return;
        }

        try {
            memoria = new Memoria();
            regs = new Registradores();
            executor = new Executor(memoria, regs);

            //a relocação só pode ser aplicada uma vez sobre os bytes ligados
            if (!relocacaoAplicada) {
                int aplicadas = Carregador.aplicarRelocacao(resultado);
                relocacaoAplicada = true;
                escrever("Relocação simples: " + aplicadas + " registro(s) M aplicado(s).");
            }

            int primeiro = Integer.MAX_VALUE;
            int ultimo = fimPrograma;
            for (Map.Entry<Integer, Byte> entrada : resultado.memoriaLigada.entrySet()) {
                memoria.setByte(entrada.getKey(), entrada.getValue() & 0xFF);
                primeiro = Math.min(primeiro, entrada.getKey());
                ultimo = Math.max(ultimo, entrada.getKey() + 1);
            }
            if (primeiro == Integer.MAX_VALUE) {
                primeiro = 0;
            }

            regs.setPC(resultado.enderecoExecucao);
            regs.set(Registradores.L, ultimo);
            executor.setEnderecoFinal(ultimo);
            inicioMemoria = primeiro;
            fimMemoria = ultimo;

            escrever("Programa carregado de " + hex(primeiro) + " até " + hex(ultimo)
                    + ". PC = " + hex(resultado.enderecoExecucao) + ".");
            botaoPasso.setEnabled(true);
            botaoTudo.setEnabled(true);
            atualizarMaquina();
        } catch (RuntimeException e) {
            mostrarErro(e);
        }
    }

    private void proximoPasso() {
        try {
            boolean executou = darPasso();
            atualizarMaquina();
            if (!executou || executor.atingiuFim()) {
                terminarExecucao();
                escrever("Fim da execução.");
            }
        } catch (RuntimeException e) {
            mostrarErro(e);
            terminarExecucao();
        }
    }

    private void executarTudo() {
        int passos = 0;
        try {
            boolean continua = true;
            while (continua && passos < LIMITE_PASSOS) {
                continua = darPasso() && !executor.atingiuFim();
                passos++;
            }
            atualizarMaquina();
            if (continua) {
                escrever("Limite de " + LIMITE_PASSOS + " passos atingido (possível laço infinito).");
            } else {
                terminarExecucao();
                escrever("Execução concluída em " + passos + " passo(s).");
            }
        } catch (RuntimeException e) {
            atualizarMaquina();
            mostrarErro(e);
            terminarExecucao();
        }
    }

    //executa uma instrução e mostra no log o que o executor imprimiu (ex.: instrução não implementada)
    private boolean darPasso() {
        boolean[] executou = new boolean[1];
        String saida = capturar(() -> executou[0] = executor.executarPasso());
        escrever(saida);
        return executou[0];
    }

    private void terminarExecucao() {
        botaoPasso.setEnabled(false);
        botaoTudo.setEnabled(false);
    }

    //------------------------------ apoio ------------------------------

    private void escolherArquivoFonte() {
        JFileChooser chooser = new JFileChooser(System.getProperty("user.dir"));
        chooser.setFileFilter(new FileNameExtensionFilter("Assembly (*.asm)", "asm"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            selecionarFonte(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void selecionarFonte(String caminho) {
        limparTudo();
        campoArquivo.setText(caminho);
        try {
            areaFonte.setText(Files.readString(Paths.get(caminho)));
            areaFonte.setCaretPosition(0);
            abas.setSelectedIndex(0);
        } catch (IOException e) { mostrarErro(e); }
    }

    private void invalidarLigacao() {
        resultado = null;
        memoria = null;
        regs = null;
        executor = null;
        areaLigado.setText("");
        terminarExecucao();
        atualizarMaquina();
    }

    private void adicionarObjeto() {
        JFileChooser chooser = new JFileChooser(System.getProperty("user.dir"));
        chooser.setMultiSelectionEnabled(true);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            for (File arquivo : chooser.getSelectedFiles()) {
                String caminho = arquivo.getAbsolutePath();
                if (!modeloObjetos.contains(caminho)) {
                    modeloObjetos.addElement(caminho);
                    invalidarLigacao();
                }
            }
        }
    }

    private void limparTudo() {
        areaLog.setText("");

        areaFonte.setText("");
        areaMacros.setText("");
        areaObjeto.setText("");
        areaLigado.setText("");
        modeloSimbolos.setRowCount(0);
        campoArquivo.setText("");
        modeloObjetos.clear();
        campoProgaddr.setText("0");
        origemMacros = null;
        resultado = null;
        memoria = null;
        regs = null;
        executor = null;
        terminarExecucao();
        atualizarMaquina();
    }

    private void atualizarMaquina() {
        if (regs == null) {
            areaRegistradores.setText("Nenhum programa carregado.\nUse a etapa 4.");
            areaMemoria.setText("");
            return;
        }

        String[] simbolosCC = { "<", "=", ">" };
        int cc = regs.getCC();

        StringBuilder texto = new StringBuilder();
        texto.append(" A  : ").append(regs.hex(Registradores.A)).append(" (decimal: ").append(regs.get(Registradores.A)).append(")\n");
        texto.append(" X  : ").append(regs.hex(Registradores.X)).append("\n");
        texto.append(" L  : ").append(regs.hex(Registradores.L)).append("\n");
        texto.append(" B  : ").append(regs.hex(Registradores.B)).append("\n");
        texto.append(" S  : ").append(regs.hex(Registradores.S)).append("\n");
        texto.append(" T  : ").append(regs.hex(Registradores.T)).append("\n");
        texto.append(" F  : ").append(regs.hex(Registradores.F)).append("\n");
        texto.append(" PC : ").append(regs.hex(Registradores.PC)).append("\n");
        texto.append(" SW : ").append(regs.hex(Registradores.SW)).append("\n");
        texto.append(" CC : ").append(cc < 3 ? simbolosCC[cc] : "?").append("\n");
        areaRegistradores.setText(texto.toString());

        areaMemoria.setText(textoMemoria());
        areaMemoria.setCaretPosition(0);
    }

    private String textoMemoria() {
        StringBuilder texto = new StringBuilder();
        int pc = regs.getPC();
        int inicio = inicioMemoria - (inicioMemoria % 16);
        int linhas = 0;

        for (int linha = inicio; linha < fimMemoria && linhas < MAX_LINHAS_MEMORIA; linha += 16) {
            texto.append(pc >= linha && pc < linha + 16 ? "> " : "  ");
            texto.append(String.format("%06X: ", linha));
            for (int i = 0; i < 16 && linha + i < memoria.tamanho(); i++) {
                texto.append(String.format("%02X ", memoria.getByte(linha + i)));
            }
            texto.append("\n");
            linhas++;
        }
        return texto.toString();
    }

    //roda uma tarefa e devolve o que ela imprimiu no console
    private String capturar(Runnable tarefa) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, java.nio.charset.StandardCharsets.UTF_8));
        try {
            tarefa.run();
        } finally {
            System.setOut(original);
        }
        return buffer.toString(java.nio.charset.StandardCharsets.UTF_8).trim();
    }

    private void escrever(String texto) {
        if (texto == null || texto.isEmpty()) {
            return;
        }
        areaLog.append(texto + "\n");
        areaLog.setCaretPosition(areaLog.getDocument().getLength());
    }

    private void mostrarErro(Exception e) {
        escrever("FALHA: " + (e.getMessage() != null ? e.getMessage() : e.toString()));
    }

    private void mostrarArquivo(String caminho) {
        try {
            JTextArea destino = caminho.equals(ARQUIVO_MACROS) ? areaMacros : caminho.equals(ARQUIVO_OBJETO) ? areaObjeto : areaLigado;
            destino.setText(String.join("\n", Files.readAllLines(Paths.get(caminho))));
            destino.setCaretPosition(0);
            abas.setSelectedIndex(caminho.equals(ARQUIVO_MACROS) ? 1 : caminho.equals(ARQUIVO_OBJETO) ? 3 : 4);
        } catch (IOException e) {
            escrever("Não foi possível ler o arquivo " + caminho);
        }
    }

    private int lerProgaddr() {
        String texto = campoProgaddr.getText().trim();
        try {
            return Integer.parseInt(texto, 16);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("PROGADDR inválido (esperado hexadecimal): " + texto);
        }
    }

    private String hex(int valor) {
        return String.format("%06X", valor);
    }

    //nome do módulo no registro H: até 6 letras ou dígitos, tirado do nome do arquivo
    private String nomeDoModulo(String caminho) {
        String nome = new File(caminho).getName();
        int ponto = nome.indexOf('.');
        if (ponto > 0) {
            nome = nome.substring(0, ponto);
        }
        nome = nome.replaceAll("[^A-Za-z0-9]", "").toUpperCase();
        if (nome.isEmpty()) {
            nome = "PROG";
        }
        return nome.length() > 6 ? nome.substring(0, 6) : nome;
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            //se falhar, usa o visual padrão do Java
        }
        SwingUtilities.invokeLater(() -> new InterfaceIntegrada().setVisible(true));
    }
}
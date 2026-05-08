import java.util.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;


//  SISTEMA DE CONTROLE DE ACESSO  DA FAZENDA COORPORATIVA



// 1. ENUMS

enum NivelAcesso {
    VISITANTE, FUNCIONARIO, ADMINISTRADOR
}

enum Area {
    RECEPCAO, REFEITORIO, BANHEIRO,
    ESCRITORIO, SALA_REUNIAO, ALMOXARIFADO,
    SALA_SERVIDORES, DIRETORIA
}


// 2. MODELS

class Usuario {
    private static int contadorId = 1;

    int         id;
    String      login;
    String      senha;  // APENAS TEXTO NAO CONSEGUI FAZER COM HASH UNICO
    String      nome;
    NivelAcesso nivel;
    boolean     ativo;

    Usuario(String login, String senha, String nome, NivelAcesso nivel) {
        this.id    = contadorId++;
        this.login = login;
        this.senha = senha;
        this.nome  = nome;
        this.nivel = nivel;
        this.ativo = true;
    }

    boolean verificarSenha(String senhaDigitada) {
        return this.senha.equals(senhaDigitada);
    }

    public String toString() {
        return "[" + id + "] " + nome + " (login: " + login + " | nivel: " + nivel + " | " + (ativo ? "ATIVO" : "INATIVO") + ")";
    }
}

class RegistroAcesso {
    String        loginUsuario;
    String        nomeArea;
    boolean       autorizado;
    LocalDateTime dataHora;

    RegistroAcesso(String login, String nomeArea, boolean autorizado) {
        this.loginUsuario = login;
        this.nomeArea     = nomeArea;
        this.autorizado   = autorizado;
        this.dataHora     = LocalDateTime.now();
    }

    public String toString() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        return "[" + dataHora.format(fmt) + "] " + loginUsuario + " -> " + nomeArea + " : " + (autorizado ? "AUTORIZADO" : "NEGADO");
    }
}


// 3. SERVICES  onde armazena nossos tres usuarios de teste

class UsuarioService {
    List<Usuario> usuarios = new ArrayList<>();

    UsuarioService() {
        cadastrar("maina.lindo",      "admin123", "dono da fazendinha ", NivelAcesso.ADMINISTRADOR);
        cadastrar("nicolas.popozudo",  "senha123", "nicolas maligno",                NivelAcesso.FUNCIONARIO);
        cadastrar("didi.cabeludo", "senha456", "didi black power",               NivelAcesso.VISITANTE);
    }


// Primeiro verifica se o login já existe
//Se existir: imprime erro e retorna null (nada)
//Se não existir: cria o usuario, adiciona na lista e retorna ele

    Usuario cadastrar(String login, String senha, String nome, NivelAcesso nivel) {
        if (buscarPorLogin(login) != null) {
            System.out.println("  Erro: login '" + login + "' ja esta em uso.");
            return null;
        }
        Usuario u = new Usuario(login, senha, nome, nivel);
        usuarios.add(u);
        return u;
    }
//Aceita null em qualquer campo. obs: não alterar este campo
//!novoNome.isEmpty() = garante que não salva uma string vazia

    void editar(int id, String novoNome, NivelAcesso novoNivel, String novaSenha) {
        Usuario u = buscarPorId(id);
        if (u == null) { System.out.println("  Usuario nao encontrado."); return; }
        if (novoNome  != null && !novoNome.isEmpty())  u.nome  = novoNome;
        if (novoNivel != null)                         u.nivel = novoNivel;
        if (novaSenha != null && !novaSenha.isEmpty()) u.senha = novaSenha;
    }

    void desativar(int id) {
        Usuario u = buscarPorId(id);
        if (u != null) u.ativo = false;
    }

    void reativar(int id) {
        Usuario u = buscarPorId(id);
        if (u != null) u.ativo = true;
    }

// Busca o usuário pelo login
//Se não existe → null
//Se está inativo → null
//Se a senha não bate → null
//Se passou tudo → retorna o usuário

    Usuario autenticar(String login, String senha) {
        Usuario u = buscarPorLogin(login);
        if (u == null || !u.ativo || !u.verificarSenha(senha)) return null;
        return u;
    }


//for (Usuario u : usuarios) → for-each: percorre cada item da lista
//equalsIgnoreCase → compara sem diferenciar maiúsculas de minúsculas (nicolas.popozudo = NICOLAS.POPOZUDO)


    Usuario buscarPorId(int id) {
        for (Usuario u : usuarios)
            if (u.id == id) return u;
        return null;
    }

    Usuario buscarPorLogin(String login) {
        for (Usuario u : usuarios)
            if (u.login.equalsIgnoreCase(login)) return u;
        return null;
    }
}

class AcessoService {
    List<RegistroAcesso> historico = new ArrayList<>();

    // DEFINE Nível mínimo de cada área

    NivelAcesso nivelMinimo(Area area) {
        return switch (area) {
            case RECEPCAO, REFEITORIO, BANHEIRO               -> NivelAcesso.VISITANTE;
            case ESCRITORIO, SALA_REUNIAO, ALMOXARIFADO        -> NivelAcesso.FUNCIONARIO;
            case SALA_SERVIDORES, DIRETORIA                    -> NivelAcesso.ADMINISTRADOR;
        };
    }

    // Nome legível de cada área


    String nomeArea(Area area) {
        return switch (area) {
            case RECEPCAO        -> "Recepcao";
            case REFEITORIO      -> "Refeitorio";
            case BANHEIRO        -> "Banheiro";
            case ESCRITORIO      -> "Escritorio";
            case SALA_REUNIAO    -> "Sala de Reuniao";
            case ALMOXARIFADO    -> "Almoxarifado";
            case SALA_SERVIDORES -> "Sala de Servidores";
            case DIRETORIA       -> "Diretoria";
        };
    }
// aqui encontramos o coracao do nosso sistema
// usuario.nivel.ordinal() → pega o número do nível (0, 1 ou 2)
//Compara com o nível mínimo da área
//Sempre registra no histórico, seja autorizado ou negado



    boolean tentarAcesso(Usuario usuario, Area area) {
        if (!usuario.ativo) {
            historico.add(new RegistroAcesso(usuario.login, nomeArea(area), false));
            return false;
        }
        boolean autorizado = usuario.nivel.ordinal() >= nivelMinimo(area).ordinal();
        historico.add(new RegistroAcesso(usuario.login, nomeArea(area), autorizado));
        return autorizado;
    }

    List<RegistroAcesso> getPorUsuario(String login) {
        List<RegistroAcesso> lista = new ArrayList<>();
        for (RegistroAcesso r : historico)
            if (r.loginUsuario.equalsIgnoreCase(login)) lista.add(r);
        return lista;
    }

    List<RegistroAcesso> getNegados() {
        List<RegistroAcesso> lista = new ArrayList<>();
        for (RegistroAcesso r : historico)
            if (!r.autorizado) lista.add(r);
        return lista;
    }
}


// 4. MENUS

class Menu {
    UsuarioService usuarios;
    AcessoService  acessos;
    Scanner        sc = new Scanner(System.in);
    String         LINHA = "-------------------------------------------------------";

    Menu(UsuarioService usuarios, AcessoService acessos) {
        this.usuarios = usuarios;
        this.acessos  = acessos;
    }

    void iniciar() {
        System.out.println("=======================================================");
        System.out.println("  CONTROLE DE ACESSO FAZENDINHA ");
        System.out.println("   maina.lindo/admin123 | nicolas.popozudo/senha123 | didi.cabeludo/senha456");
        System.out.println("=======================================================");

        boolean continuar = true;
        while (continuar) continuar = telaLogin();

        System.out.println("\nSistema encerrado.");
    }

    boolean telaLogin() {
        System.out.println("\n" + LINHA);
        System.out.println("  [1] Login   [0] Sair");
        System.out.println(LINHA);

        int op = lerInt("  Opcao: ", 0, 1);
        if (op == 0) return false;

        String login = lerString("  Login: ");
        String senha = lerString("  Senha: ");

        Usuario usuario = usuarios.autenticar(login, senha);
        if (usuario == null) {
            System.out.println("\n  Login ou senha incorretos.");
            return true;
        }

        System.out.println("\n  Bem-vindo(a), " + usuario.nome + "!");

        if (usuario.nivel == NivelAcesso.ADMINISTRADOR)
            menuAdmin(usuario);
        else
            menuUsuario(usuario);

        return true;
    }

    void menuUsuario(Usuario usuario) {
        boolean logado = true;
        while (logado) {
            System.out.println("\n" + LINHA);
            System.out.println("  " + usuario.nome + " [" + usuario.nivel + "]");
            System.out.println("  [1] Solicitar acesso   [2] Meu historico   [0] Logout");
            System.out.println(LINHA);

            switch (lerInt("  Opcao: ", 0, 2)) {
                case 1 -> solicitarAcesso(usuario);
                case 2 -> exibirRegistros(acessos.getPorUsuario(usuario.login));
                case 0 -> logado = false;
            }
        }
    }

    void menuAdmin(Usuario admin) {
        boolean logado = true;
        while (logado) {
            System.out.println("\n" + LINHA);
            System.out.println("  ADMINISTRADOR");
            System.out.println("  [1] Solicitar acesso     [2] Meu historico");
            System.out.println("  [3] Cadastrar usuario    [4] Listar usuarios");
            System.out.println("  [5] Editar usuario       [6] Desativar/Reativar");
            System.out.println("  [7] Historico completo   [8] Acessos negados");
            System.out.println("  [9] Historico por login  [0] Logout");
            System.out.println(LINHA);

            switch (lerInt("  Opcao: ", 0, 9)) {
                case 1 -> solicitarAcesso(admin);
                case 2 -> exibirRegistros(acessos.getPorUsuario(admin.login));
                case 3 -> cadastrarUsuario();
                case 4 -> listarUsuarios();
                case 5 -> editarUsuario();
                case 6 -> desativarReativar();
                case 7 -> exibirRegistros(acessos.historico);
                case 8 -> exibirRegistros(acessos.getNegados());
                case 9 -> { String l = lerString("  Login: "); exibirRegistros(acessos.getPorUsuario(l)); }
                case 0 -> logado = false;
            }
        }
    }

    void solicitarAcesso(Usuario usuario) {
        Area[] areas = Area.values();
        System.out.println("\n  Areas disponiveis:");
        for (int i = 0; i < areas.length; i++)
            System.out.println("  [" + (i+1) + "] " + acessos.nomeArea(areas[i]) + " (min: " + acessos.nivelMinimo(areas[i]) + ")");
        System.out.println("  [0] Cancelar");

        int op = lerInt("  Area: ", 0, areas.length);
        if (op == 0) return;

        Area area = areas[op - 1];
        boolean ok = acessos.tentarAcesso(usuario, area);

        if (ok)
            System.out.println("\n  ACESSO AUTORIZADO -> " + acessos.nomeArea(area));
        else
            System.out.println("\n  ACESSO NEGADO -> " + acessos.nomeArea(area) + " (nivel insuficiente: " + usuario.nivel + ")");
    }

    void cadastrarUsuario() {
        System.out.println("\n  -- Cadastrar Usuario --");
        String login = lerString("  Login: ");
        String senha = lerString("  Senha: ");
        String nome  = lerString("  Nome:  ");
        System.out.println("  [1] Visitante  [2] Funcionario  [3] Administrador");
        NivelAcesso nivel = switch (lerInt("  Nivel: ", 1, 3)) {
            case 1 -> NivelAcesso.VISITANTE;
            case 2 -> NivelAcesso.FUNCIONARIO;
            default -> NivelAcesso.ADMINISTRADOR;
        };
        Usuario u = usuarios.cadastrar(login, senha, nome, nivel);
        if (u != null) System.out.println("  Usuario criado com ID " + u.id);
    }

    void listarUsuarios() {
        System.out.println("\n  -- Usuarios cadastrados --");
        for (Usuario u : usuarios.usuarios)
            System.out.println("  " + u);
    }

    void editarUsuario() {
        listarUsuarios();
        int id = lerInt("\n  ID para editar: ", 1, 9999);
        if (usuarios.buscarPorId(id) == null) { System.out.println("  Nao encontrado."); return; }

        System.out.println("  (Enter para manter o valor atual)");
        String novoNome  = lerStringOpcional("  Novo nome:  ");
        String novaSenha = lerStringOpcional("  Nova senha: ");
        System.out.println("  [1] Visitante  [2] Funcionario  [3] Admin  [0] Manter");
        NivelAcesso novoNivel = switch (lerInt("  Nivel: ", 0, 3)) {
            case 1 -> NivelAcesso.VISITANTE;
            case 2 -> NivelAcesso.FUNCIONARIO;
            case 3 -> NivelAcesso.ADMINISTRADOR;
            default -> null;
        };
        usuarios.editar(id,
                novoNome.isEmpty()  ? null : novoNome,
                novoNivel,
                novaSenha.isEmpty() ? null : novaSenha);
        System.out.println("  Usuario atualizado.");
    }

    void desativarReativar() {
        listarUsuarios();
        int id = lerInt("\n  ID: ", 1, 9999);
        Usuario u = usuarios.buscarPorId(id);
        if (u == null) { System.out.println("  Nao encontrado."); return; }

        System.out.print("  " + (u.ativo ? "Desativar" : "Reativar") + " " + u.nome + "? (S/N): ");
        String r = sc.nextLine().trim();
        if (r.equalsIgnoreCase("s")) {
            if (u.ativo) usuarios.desativar(id);
            else         usuarios.reativar(id);
            System.out.println("  Operacao realizada.");
        }
    }

    void exibirRegistros(List<RegistroAcesso> registros) {
        if (registros.isEmpty()) { System.out.println("  Nenhum registro."); return; }
        System.out.println("  Total: " + registros.size());
        for (RegistroAcesso r : registros)
            System.out.println("  " + r);
    }

    //Leitura segura
    String lerString(String prompt) {
        while (true) {
            System.out.print(prompt);
            String entrada = sc.nextLine().trim();
            if (!entrada.isEmpty()) return entrada;
            System.out.println("  Entrada nao pode ser vazia.");
        }
    }

    String lerStringOpcional(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    int lerInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            try {
                int valor = Integer.parseInt(sc.nextLine().trim());
                if (valor >= min && valor <= max) return valor;
                System.out.println("  Digite um numero entre " + min + " e " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("  Entrada invalida. Digite um numero.");
            }
        }
    }
}



// 5. PONTO DE ENTRADA
// Cria o serviço de usuários (já contem os 3 de teste)
//Cria o serviço de acessos (começa vazio)
//Cria o menu passando os dois serviços
//Chama iniciar() que entra no loop principal

public class Main {
    public static void main(String[] args) {
        UsuarioService usuarios = new UsuarioService();
        AcessoService  acessos  = new AcessoService();
        Menu           menu     = new Menu(usuarios, acessos);
        menu.iniciar();
    }
}

package br.ufpr.hrms.modulo.colaboradores.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "colaboradores",
        uniqueConstraints = {
                @jakarta.persistence.UniqueConstraint(
                        name = "uk_colaboradores_cpf",
                        columnNames = "cpf"
                ),
                @jakarta.persistence.UniqueConstraint(
                        name = "uk_colaboradores_email_pessoal",
                        columnNames = "email_pessoal"
                ),
                @jakarta.persistence.UniqueConstraint(
                        name = "uk_colaboradores_identidade_id",
                        columnNames = "identidade_id"
                )
        }
)
public class Colaborador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome_completo", nullable = false, length = 150)
    private String nomeCompleto;

    @Column(nullable = false, length = 11)
    private String cpf;

    @Column(name = "data_nascimento", nullable = false)
    private LocalDate dataNascimento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Sexo sexo;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_civil", nullable = false, length = 20)
    private EstadoCivil estadoCivil;

    @Column(nullable = false, length = 8)
    private String cep;

    @Column(nullable = false, length = 160)
    private String logradouro;

    @Column(nullable = false, length = 20)
    private String numero;

    @Column(length = 100)
    private String complemento;

    @Column(nullable = false, length = 100)
    private String bairro;

    @Column(nullable = false, length = 100)
    private String cidade;

    @Column(nullable = false, length = 2)
    private String uf;

    @Column(length = 20)
    private String rg;

    @Column(name = "email_pessoal", length = 254)
    private String emailPessoal;

    @Column(length = 20)
    private String telefone;

    // Id da conta no Keycloak (claim "sub"), gravado na efetivação. As contas do seed "demo" são vinculadas
    // no primeiro login (ColaboradorAutenticadoResolver): o SQL do seed não conhece os ids gerados pelo Keycloak.
    @Column(name = "identidade_id", length = 36)
    private String identidadeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private StatusColaborador status;

    @Column(name = "foto_chave_armazenamento", length = 512)
    private String fotoChaveArmazenamento;

    @Column(name = "foto_checksum", length = 64)
    private String fotoChecksum;

    @Column(name = "foto_tamanho_bytes")
    private Long fotoTamanhoBytes;

    @Column(name = "foto_versao", length = 36)
    private String fotoVersao;

    @OneToMany(mappedBy = "colaborador")
    private final List<ContratoTrabalho> contratos = new ArrayList<>();

    @OneToMany(mappedBy = "colaborador")
    private final List<Dependente> dependentes = new ArrayList<>();

    public Colaborador(
            String nomeCompleto,
            String cpf,
            LocalDate dataNascimento,
            Sexo sexo,
            EstadoCivil estadoCivil,
            String cep,
            String logradouro,
            String numero,
            String complemento,
            String bairro,
            String cidade,
            String uf
    ) {
        this(
                nomeCompleto,
                cpf,
                dataNascimento,
                sexo,
                estadoCivil,
                cep,
                logradouro,
                numero,
                complemento,
                bairro,
                cidade,
                uf,
                null,
                null,
                null
        );
    }

    public Colaborador(
            String nomeCompleto,
            String cpf,
            LocalDate dataNascimento,
            Sexo sexo,
            EstadoCivil estadoCivil,
            String cep,
            String logradouro,
            String numero,
            String complemento,
            String bairro,
            String cidade,
            String uf,
            String rg,
            String emailPessoal,
            String telefone
    ) {
        this.nomeCompleto = nomeCompleto;
        this.cpf = cpf;
        this.dataNascimento = dataNascimento;
        this.sexo = sexo;
        this.estadoCivil = estadoCivil;
        this.cep = cep;
        this.logradouro = logradouro;
        this.numero = numero;
        this.complemento = complemento;
        this.bairro = bairro;
        this.cidade = cidade;
        this.uf = uf;
        this.rg = rg;
        this.emailPessoal = emailPessoal;
        this.telefone = telefone;
        this.status = StatusColaborador.ADMISSAO_EM_ANDAMENTO;
    }

    public void marcarComoCancelada() {
        this.status = StatusColaborador.CANCELADA;
    }

    public void atualizarFoto(String chave, String checksum, Long tamanhoBytes, String versao) {
        this.fotoChaveArmazenamento = chave;
        this.fotoChecksum = checksum;
        this.fotoTamanhoBytes = tamanhoBytes;
        this.fotoVersao = versao;
    }

    public void efetivar() {
        this.status = StatusColaborador.ATIVO;
    }

    public void vincularIdentidade(String identidadeId) {
        this.identidadeId = identidadeId;
    }

    public void atualizarDadosPessoais(
            String nomeCompleto,
            LocalDate dataNascimento,
            Sexo sexo,
            EstadoCivil estadoCivil,
            String cep,
            String logradouro,
            String numero,
            String complemento,
            String bairro,
            String cidade,
            String uf
    ) {
        atualizarDadosPessoais(
                nomeCompleto,
                dataNascimento,
                sexo,
                estadoCivil,
                cep,
                logradouro,
                numero,
                complemento,
                bairro,
                cidade,
                uf,
                this.rg,
                this.emailPessoal,
                this.telefone
        );
    }

    public void atualizarDadosPessoais(
            String nomeCompleto,
            LocalDate dataNascimento,
            Sexo sexo,
            EstadoCivil estadoCivil,
            String cep,
            String logradouro,
            String numero,
            String complemento,
            String bairro,
            String cidade,
            String uf,
            String rg,
            String emailPessoal,
            String telefone
    ) {
        this.nomeCompleto = nomeCompleto;
        this.dataNascimento = dataNascimento;
        this.sexo = sexo;
        this.estadoCivil = estadoCivil;
        this.cep = cep;
        this.logradouro = logradouro;
        this.numero = numero;
        this.complemento = complemento;
        this.bairro = bairro;
        this.cidade = cidade;
        this.uf = uf;
        this.rg = rg;
        this.emailPessoal = emailPessoal;
        this.telefone = telefone;
    }

    public void reiniciarAdmissao(
            String nomeCompleto,
            LocalDate dataNascimento,
            Sexo sexo,
            EstadoCivil estadoCivil,
            String cep,
            String logradouro,
            String numero,
            String complemento,
            String bairro,
            String cidade,
            String uf
    ) {
        atualizarDadosPessoais(
                nomeCompleto,
                dataNascimento,
                sexo,
                estadoCivil,
                cep,
                logradouro,
                numero,
                complemento,
                bairro,
                cidade,
                uf
        );
        this.status = StatusColaborador.ADMISSAO_EM_ANDAMENTO;
    }

    public void reiniciarAdmissao(
            String nomeCompleto,
            LocalDate dataNascimento,
            Sexo sexo,
            EstadoCivil estadoCivil,
            String cep,
            String logradouro,
            String numero,
            String complemento,
            String bairro,
            String cidade,
            String uf,
            String rg,
            String emailPessoal,
            String telefone
    ) {
        atualizarDadosPessoais(
                nomeCompleto,
                dataNascimento,
                sexo,
                estadoCivil,
                cep,
                logradouro,
                numero,
                complemento,
                bairro,
                cidade,
                uf,
                rg,
                emailPessoal,
                telefone
        );
        this.status = StatusColaborador.ADMISSAO_EM_ANDAMENTO;
    }
}

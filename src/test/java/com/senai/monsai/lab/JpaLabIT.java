package com.senai.monsai.lab;

import com.senai.monsai.domain.entity.Asilo;
import com.senai.monsai.domain.entity.Idoso;
import com.senai.monsai.domain.repository.AlertaRepository;
import com.senai.monsai.domain.repository.AsiloRepository;
import com.senai.monsai.domain.repository.AuditoriaFaixaRepository;
import com.senai.monsai.domain.repository.DispositivoRepository;
import com.senai.monsai.domain.repository.FaixaReferenciaRepository;
import com.senai.monsai.domain.repository.IdosoRepository;
import com.senai.monsai.domain.repository.MensagemMqttRepository;
import com.senai.monsai.domain.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.LazyInitializationException;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * LABORATÓRIO JPA do Monsai - pratique os conceitos no seu próprio projeto.
 *
 * Como rodar:
 *   .\mvnw test -Dtest=JpaLabIT
 *
 * Cada exercício demonstra um conceito e termina com "Pratique:" - variações
 * para você quebrar/consertar e observar o SQL no console.
 * Nenhum arquivo de produção é alterado por esta classe.
 */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
class JpaLabIT {

    @Autowired private AsiloRepository asiloRepository;
    @Autowired private IdosoRepository idosoRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private DispositivoRepository dispositivoRepository;
    @Autowired private AlertaRepository alertaRepository;
    @Autowired private MensagemMqttRepository mensagemMqttRepository;
    @Autowired private FaixaReferenciaRepository faixaReferenciaRepository;
    @Autowired private AuditoriaFaixaRepository auditoriaFaixaRepository;
    @Autowired private PlatformTransactionManager txManager;
    @Autowired private EntityManagerFactory entityManagerFactory;
    @Autowired private EntityManager entityManager;

    private TransactionTemplate tx;
    private Statistics stats;

    @BeforeEach
    void setup() {
        tx = new TransactionTemplate(txManager);
        stats = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();

        // Limpa na ordem correta (filhos -> pais) para cada exercício começar do zero.
        mensagemMqttRepository.deleteAll();
        alertaRepository.deleteAll();
        faixaReferenciaRepository.deleteAll();
        auditoriaFaixaRepository.deleteAll();
        usuarioRepository.deleteAll();
        idosoRepository.deleteAll();
        dispositivoRepository.deleteAll();
        asiloRepository.deleteAll();
    }

    // =====================================================================
    // EX 1 - LAZY: a coleção só carrega dentro da transação
    // =====================================================================

    @Test
    @DisplayName("EX 1a: acessar coleção LAZY fora da transação estoura LazyInitializationException")
    void ex1a_lazyForaDeTransacao() {
        Asilo asilo = criarAsilo("10000000000111", "Asilo Lazy");
        Idoso idoso = criarIdoso(asilo, "CPF-EX1", "Fulano");

        // Quando findById retorna, a sessão (persistence context) já foi fechada.
        Idoso carregado = idosoRepository.findById(idoso.getId()).orElseThrow();

        assertThrows(LazyInitializationException.class,
                () -> carregado.getUsuarios().size());

        // Pratique: troque getUsuarios() por getAsilo().getNome() - funciona?
        // Por quê? (dica: @ManyToOne/@OneToOne são EAGER por padrão no JPA)
    }

    @Test
    @DisplayName("EX 1b: dentro de uma transação, a mesma coleção carrega normalmente")
    void ex1b_lazyDentroDeTransacao() {
        Asilo asilo = criarAsilo("10000000000222", "Asilo Lazy 2");
        Idoso idoso = criarIdoso(asilo, "CPF-EX1B", "Beltrano");

        tx.executeWithoutResult(status -> {
            Idoso dentro = idosoRepository.findById(idoso.getId()).orElseThrow();
            assertDoesNotThrow(() -> dentro.getUsuarios().size());
        });

        // Pratique: comente o tx.executeWithoutResult e rode de novo - veja o erro voltar.
    }

    // =====================================================================
    // EX 2 - CACHE DE 1º NÍVEL: mesma entidade = mesma instância
    // =====================================================================

    @Test
    @DisplayName("EX 2: buscar o mesmo id duas vezes na mesma transação retorna a MESMA instância")
    void ex2_cachePrimeiroNivel() {
        Asilo asilo = criarAsilo("20000000000111", "Asilo Cache");
        Idoso idoso = criarIdoso(asilo, "CPF-EX2", "Ciclano");

        tx.executeWithoutResult(status -> {
            Idoso a = idosoRepository.findById(idoso.getId()).orElseThrow();
            Idoso b = idosoRepository.findById(idoso.getId()).orElseThrow();

            // Mesma instância -> o segundo findById nem emite SQL (cache de 1º nível).
            assertThat(a).isSameAs(b);
        });

        // Pratique: entre as duas buscas, adicione entityManager.clear();
        // Rode e veja que agora a == b falha (duas instâncias, dois SELECTs).
    }

    // =====================================================================
    // EX 3 - DIRTY CHECKING e @Transactional(readOnly = true)
    // =====================================================================

    @Test
    @DisplayName("EX 3a: alterar o objeto SEM save() persiste no commit (dirty checking)")
    void ex3a_dirtyChecking() {
        Asilo asilo = criarAsilo("30000000000111", "Asilo Dirty");
        Idoso idoso = criarIdoso(asilo, "CPF-EX3A", "Nome Original");

        tx.executeWithoutResult(status -> {
            Idoso dentro = idosoRepository.findById(idoso.getId()).orElseThrow();
            dentro.setNome("Nome Alterado Sem Save");
            // nenhum save() aqui!
        });

        assertThat(idosoRepository.findById(idoso.getId()).orElseThrow().getNome())
                .isEqualTo("Nome Alterado Sem Save");
    }

    @Test
    @DisplayName("EX 3b: em transação readOnly, a mesma alteração NÃO é persistida")
    void ex3b_readOnlyNaoPersiste() {
        Asilo asilo = criarAsilo("30000000000222", "Asilo RO");
        Idoso idoso = criarIdoso(asilo, "CPF-EX3B", "Nome Original");

        TransactionTemplate readOnly = new TransactionTemplate(txManager);
        readOnly.setReadOnly(true);
        readOnly.executeWithoutResult(status -> {
            Idoso dentro = idosoRepository.findById(idoso.getId()).orElseThrow();
            dentro.setNome("Nao Deve Persistir");
        });

        assertThat(idosoRepository.findById(idoso.getId()).orElseThrow().getNome())
                .isEqualTo("Nome Original");

        // Pratique: remova o setReadOnly(true) e veja o teste falhar (agora persiste).
    }

    // =====================================================================
    // EX 4 - N+1: 1 query para a lista + N queries para cada coleção
    // =====================================================================

    @Test
    @DisplayName("EX 4: N+1 - 1 query para asilos + N queries para as coleções de idosos")
    void ex4_nMaisUm() {
        Asilo a1 = criarAsilo("40000000000111", "Asilo N1");
        Asilo a2 = criarAsilo("40000000000222", "Asilo N2");
        criarIdoso(a1, "CPF-N1", "Idoso 1");
        criarIdoso(a1, "CPF-N2", "Idoso 2");
        criarIdoso(a2, "CPF-N3", "Idoso 3");

        tx.executeWithoutResult(status -> {
            stats.clear();
            List<Asilo> asilos = asiloRepository.findAll();
            asilos.forEach(a -> a.getIdosos().size()); // dispara 1 SELECT por asilo
            long queries = stats.getPrepareStatementCount();

            // 1 SELECT dos asilos + 1 SELECT de idosos por asilo
            assertThat(queries).isEqualTo(1 + asilos.size());
        });

        // Pratique: elimine o N+1 sem tocar no repositório:
        //   asilos.forEach(a -> a.getIdosos().size());
        // troque por uma única JPQL com "LEFT JOIN FETCH a.idosos" via entityManager.createQuery
        // e verifique que stats.getPrepareStatementCount() passa a ser 1.
    }

    // =====================================================================
    // EX 5 - SQL JOIN: INNER (JOIN FETCH) vs LEFT JOIN
    // =====================================================================

    @Test
    @DisplayName("EX 5: JOIN FETCH esconde asilo vazio; LEFT JOIN FETCH mantém")
    void ex5_joinVsLeftJoin() {
        criarAsilo("50000000000111", "Asilo Com Idosos");
        criarAsilo("50000000000222", "Asilo Vazio");

        // (recria os idosos do primeiro asilo)
        Asilo comIdosos = asiloRepository.findAll().stream()
                .filter(a -> a.getNome().equals("Asilo Com Idosos"))
                .findFirst().orElseThrow();
        criarIdoso(comIdosos, "CPF-J1", "Idoso J1");

        tx.executeWithoutResult(status -> {
            // INNER JOIN: apenas asilos que POSSUEM idosos
            List<Asilo> comInner = entityManager.createQuery(
                            "SELECT DISTINCT a FROM Asilo a JOIN FETCH a.idosos", Asilo.class)
                    .getResultList();

            // LEFT JOIN: todos os asilos, com ou sem idosos
            List<Asilo> comLeft = entityManager.createQuery(
                            "SELECT DISTINCT a FROM Asilo a LEFT JOIN FETCH a.idosos", Asilo.class)
                    .getResultList();

            assertThat(comInner).extracting(Asilo::getNome)
                    .containsExactly("Asilo Com Idosos");
            assertThat(comLeft).extracting(Asilo::getNome)
                    .containsExactlyInAnyOrder("Asilo Com Idosos", "Asilo Vazio");
        });

        // Pratique: remova o DISTINCT das queries - o asilo com 1 idoso aparece 1x,
        // mas se criar 3 idosos no mesmo asilo, ele aparece 3x no resultado do JOIN FETCH. Por quê?
    }

    // =====================================================================
    // EX 6 - PROPAGAÇÃO: REQUIRES_NEW commita mesmo se a externa der rollback
    // =====================================================================

    @Test
    @DisplayName("EX 6: REQUIRES_NEW - transação interna persiste mesmo com rollback da externa")
    void ex6_requiresNew() {
        TransactionTemplate interna = new TransactionTemplate(txManager);
        interna.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        assertThrows(IllegalStateException.class, () ->
                tx.executeWithoutResult(status -> {
                    interna.executeWithoutResult(statusInterno -> {
                        Asilo a = new Asilo();
                        a.setNome("Asilo Requer Novo");
                        a.setCnpj("60000000000111");
                        a.setAtivo(true);
                        asiloRepository.save(a);
                    });
                    throw new IllegalStateException("força rollback da transação externa");
                })
        );

        // A interna commitou antes do rollback da externa -> o dado existe.
        assertThat(asiloRepository.existsByCnpj("60000000000111")).isTrue();

        // Pratique: troque REQUIRES_NEW por PROPAGATION_REQUIRED e rode de novo:
        // agora tudo é uma transação só e o asilo NÃO existe (rollback total).
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private Asilo criarAsilo(String cnpj, String nome) {
        Asilo asilo = new Asilo();
        asilo.setNome(nome);
        asilo.setCnpj(cnpj);
        asilo.setAtivo(true);
        return asiloRepository.save(asilo);
    }

    private Idoso criarIdoso(Asilo asilo, String cpf, String nome) {
        // Usa o construtor padrão de propósito: o builder de Idoso NÃO aplica
        // o valor inicial de 'usuarios' (falta @Builder.Default) - com builder,
        // getUsuarios() poderia vir null e o EX 1 estouraria NPE em vez de
        // LazyInitializationException. Esse é um dos problemas apontados na análise.
        Idoso idoso = new Idoso();
        idoso.setNome(nome);
        idoso.setCpf(cpf);
        idoso.setAsilo(asilo);
        idoso.setAtivo(true);
        return idosoRepository.save(idoso);
    }
}

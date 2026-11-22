package br.ufpr.hrms.modulo.colaboradores.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.ufpr.hrms.exception.CnpjJaCadastradoException;
import br.ufpr.hrms.modulo.colaboradores.DTO.EstabelecimentoDTO;
import br.ufpr.hrms.modulo.colaboradores.DTO.EstabelecimentoMapper;
import br.ufpr.hrms.modulo.colaboradores.model.Empresa;
import br.ufpr.hrms.modulo.colaboradores.model.Estabelecimento;
import br.ufpr.hrms.modulo.colaboradores.repository.EmpresaRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.EstabelecimentoRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EstabelecimentoServiceTest {

    @Mock
    private EstabelecimentoRepository repository;

    @Mock
    private EmpresaRepository empresaRepository;

    @Mock
    private EstabelecimentoMapper mapper;

    @InjectMocks
    private EstabelecimentoService service;

    @Test
    void recusaCnpjJaCadastradoNaCriacao() {
        when(repository.existsByCnpj("11222333000262")).thenReturn(true);

        assertThatThrownBy(() -> service.criar(new EstabelecimentoDTO(null, "Filial", "11.222.333/0002-62", 1L)))
                .isInstanceOf(CnpjJaCadastradoException.class)
                .hasMessage("Já existe um estabelecimento com este CNPJ.");

        verify(repository, never()).save(any());
    }

    @Test
    void recusaCnpjDeOutroEstabelecimentoNaAlteracao() {
        when(repository.findById(3L)).thenReturn(Optional.of(new Estabelecimento()));
        when(repository.existsByCnpjAndIdNot("11222333000262", 3L)).thenReturn(true);

        assertThatThrownBy(() -> service.atualizar(3L, new EstabelecimentoDTO(3L, "Filial", "11222333000262", 1L)))
                .isInstanceOf(CnpjJaCadastradoException.class);

        verify(repository, never()).save(any());
    }

    @Test
    void gravaCnpjAlfanumericoNormalizado() {
        Estabelecimento entidade = new Estabelecimento();
        when(mapper.toEntity(any())).thenReturn(entidade);
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(new Empresa()));
        when(repository.save(entidade)).thenReturn(entidade);

        service.criar(new EstabelecimentoDTO(null, "Filial", "12.abc.345/01de-35", 1L));

        assertThat(entidade.getCnpj()).isEqualTo("12ABC34501DE35");
    }
}

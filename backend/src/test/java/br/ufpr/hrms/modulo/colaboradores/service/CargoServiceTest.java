package br.ufpr.hrms.modulo.colaboradores.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.ufpr.hrms.exception.FaixaSalarialInvalidaException;
import br.ufpr.hrms.modulo.colaboradores.exception.CargoComContratoAtivoException;
import br.ufpr.hrms.modulo.colaboradores.DTO.CargoDTO;
import br.ufpr.hrms.modulo.colaboradores.DTO.CargoMapper;
import br.ufpr.hrms.modulo.colaboradores.model.Cargo;
import br.ufpr.hrms.modulo.colaboradores.repository.CargoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.ContratoTrabalhoRepository;
import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CargoServiceTest {

    @Mock
    private CargoRepository repository;

    @Mock
    private CargoMapper mapper;

    @Mock
    private ContratoTrabalhoRepository contratoTrabalhoRepository;

    @InjectMocks
    private CargoService service;

    @Test
    void rejectsAnInvalidSalaryRangeOnCreation() {
        assertThatThrownBy(() -> service.criar(dto("3000.00", "3000.00")))
                .isInstanceOf(FaixaSalarialInvalidaException.class);

        verify(mapper, never()).toEntity(org.mockito.ArgumentMatchers.any());
        verify(repository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsAnInvalidSalaryRangeOnUpdate() {
        when(repository.findById(7L)).thenReturn(Optional.of(new Cargo()));

        assertThatThrownBy(() -> service.atualizar(7L, dto("3500.00", "3000.00")))
                .isInstanceOf(FaixaSalarialInvalidaException.class);

        verify(repository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void refusesToInactivateACargoWithActiveContracts() {
        Cargo cargo = new Cargo();
        cargo.setAtivo(true);
        when(repository.findById(7L)).thenReturn(Optional.of(cargo));
        when(contratoTrabalhoRepository.existsByCargoIdAndStatus(7L, StatusContrato.ATIVO)).thenReturn(true);

        assertThatThrownBy(() -> service.atualizar(7L, dto("3000.00", "5000.00", false)))
                .isInstanceOf(CargoComContratoAtivoException.class);

        verify(repository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void keepsTheCurrentActiveStateWhenItIsOmittedFromAnUpdate() {
        Cargo cargo = new Cargo();
        cargo.setAtivo(true);
        when(repository.findById(7L)).thenReturn(Optional.of(cargo));

        service.atualizar(7L, dto("3000.00", "5000.00", null));

        assertThat(cargo.getAtivo()).isTrue();
        verify(repository).save(cargo);
    }

    private CargoDTO dto(String piso, String teto) {
        return dto(piso, teto, true);
    }

    private CargoDTO dto(String piso, String teto, Boolean ativo) {
        return new CargoDTO(
                null,
                "Analista de RH",
                "2524-05",
                new BigDecimal(piso),
                new BigDecimal(teto),
                ativo
        );
    }
}

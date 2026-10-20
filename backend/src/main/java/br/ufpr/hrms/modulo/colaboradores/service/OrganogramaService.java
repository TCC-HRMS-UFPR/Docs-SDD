package br.ufpr.hrms.modulo.colaboradores.service;

import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.colaboradores.DTO.OrganogramaResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.OrganogramaResponse.ColaboradorInstitucional;
import br.ufpr.hrms.modulo.colaboradores.DTO.OrganogramaResponse.DepartamentoInstitucional;
import br.ufpr.hrms.modulo.colaboradores.model.ContratoTrabalho;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import br.ufpr.hrms.modulo.colaboradores.repository.ContratoTrabalhoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.DepartamentoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class OrganogramaService {
    private final DepartamentoRepository departamentos;
    private final ContratoTrabalhoRepository contratos;

    public OrganogramaService(DepartamentoRepository departamentos, ContratoTrabalhoRepository contratos) {
        this.departamentos = departamentos;
        this.contratos = contratos;
    }

    public OrganogramaResponse consultar() {
        var estrutura = departamentos.findAllComEstruturaInstitucional().stream().map(departamento -> {
            var gestor = departamento.getGestorResponsavel();
            boolean gestorAtivo = gestor != null && gestor.getStatus() == StatusColaborador.ATIVO;
            var unidade = departamento.getEstabelecimento();
            return new DepartamentoInstitucional(
                    departamento.getId(), departamento.getNomeDepartamento(),
                    departamento.getDepartamentoPai() == null ? null : departamento.getDepartamentoPai().getId(),
                    gestorAtivo ? gestor.getId() : null,
                    gestorAtivo ? gestor.getNomeCompleto() : null,
                    unidade.getId(), unidade.getNomeEstabelecimento(), unidade.getEmpresa().getRazaoSocial()
            );
        }).toList();
        var pessoas = contratos.findAllAtivosComDadosParaResumo(StatusColaborador.ATIVO, StatusContrato.ATIVO)
                .stream().map(this::perfil).toList();
        return new OrganogramaResponse(estrutura, pessoas);
    }

    public ColaboradorInstitucional buscarPerfil(Long id) {
        var contrato = contratos.findFirstByColaboradorIdAndStatusOrderByIdDesc(id, StatusContrato.ATIVO)
                .filter(atual -> atual.getColaborador().getStatus() == StatusColaborador.ATIVO)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Colaborador"));
        return perfil(contrato);
    }

    private ColaboradorInstitucional perfil(ContratoTrabalho contrato) {
        var departamento = contrato.getDepartamento();
        var unidade = departamento.getEstabelecimento();
        return new ColaboradorInstitucional(
                contrato.getColaborador().getId(), contrato.getColaborador().getNomeCompleto(),
                contrato.getCargo().getId(), contrato.getCargo().getTitulo(),
                departamento.getId(), departamento.getNomeDepartamento(),
                unidade.getId(), unidade.getNomeEstabelecimento(),
                unidade.getEmpresa().getRazaoSocial(), departamento.getCentroCusto(),
                contrato.getColaborador().getFotoVersao()
        );
    }
}

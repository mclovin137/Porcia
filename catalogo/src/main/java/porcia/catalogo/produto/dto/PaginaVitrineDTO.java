package porcia.catalogo.produto.dto;

import java.util.List;

public record PaginaVitrineDTO(List<ItemVitrineDTO> itens, int pagina, boolean temMais) {
}

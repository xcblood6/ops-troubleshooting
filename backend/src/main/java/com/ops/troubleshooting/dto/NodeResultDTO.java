package com.ops.troubleshooting.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NodeResultDTO {

    private String nodeKey;

    private String nodeName;

    private String status;

    private Object resultData;

    private String errorMessage;

    private Long executionId;

    public static NodeResultDTO success(String nodeKey, String nodeName, Object resultData) {
        return NodeResultDTO.builder()
                .nodeKey(nodeKey)
                .nodeName(nodeName)
                .status("SUCCESS")
                .resultData(resultData)
                .build();
    }

    public static NodeResultDTO failed(String nodeKey, String nodeName, String errorMessage) {
        return NodeResultDTO.builder()
                .nodeKey(nodeKey)
                .nodeName(nodeName)
                .status("FAILED")
                .errorMessage(errorMessage)
                .build();
    }
}

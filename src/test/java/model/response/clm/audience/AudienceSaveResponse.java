package model.response.clm.audience;

import lombok.Data;

@Data
public class AudienceSaveResponse {
    private AudienceDetails data;
    private Boolean success;
    private Object error;
}

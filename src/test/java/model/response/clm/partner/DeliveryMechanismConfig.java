package model.response.clm.partner;

import lombok.Data;

@Data
public class DeliveryMechanismConfig {
    private Boolean active;
    private Boolean selected;
    private Object refreshCycle;
}

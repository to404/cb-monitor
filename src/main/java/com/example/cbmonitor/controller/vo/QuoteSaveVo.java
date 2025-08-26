package com.example.cbmonitor.controller.vo;



import java.util.ArrayList;
import java.util.List;

import lombok.Data;


/**
 * @Date 1/23/25 15:45
 * @Author chendong
 * @Desc TODO
 */
@Data
public class QuoteSaveVo {


    private String collectionCountryCode;
    private String collectionPostCode;
    private String collectionCity;
//    @NotBlank(message = "装货地不能为空！")
    private String collectionPlaceTitle;

    private String deliveryCountryCode;
    private String deliveryPostCode;
    private String deliveryCity;
//    @NotBlank(message = "卸货地不能为空！")
    private String deliveryPlaceTitle;

    private String shippingType;

    private String collectionPlaceType;


    private String deliveryPlaceType;

    private String deliveryUnloadingType;

    //---- 货物信息 ----
    private CargoInfoVo cargoInfo = new CargoInfoVo();

    //---- 附加服务 ----
    private Integer cargoValue; // 投保货值(分)


    @lombok.Data
    public static class CargoInfoVo {

        private List<CargoInfoLTLVo> ltl = new ArrayList<>();

        private CargoInfoFTLVo ftl = new CargoInfoFTLVo();

        private boolean isADR = false;
    }


    @lombok.Data
    public static class CargoInfoLTLVo {

        // 包装类型
        private String packagingType = "FP";

        // 货物类型
        private String cargoType;

        // 包装体积(m³)
        private Integer packagingVolume;

        // 包装重量(kg)
        private Integer packagingWeight = 300;

        // 包装数量
        private Integer packagingCount = 1;

        private Integer packagingLength = 120;

        private Integer packagingWidth = 80;

        private Integer packagingHeight = 100;

    }


    @lombok.Data
    public static class CargoInfoFTLVo {

        private String cargoType = "FP";

        private Integer packagingWeight = 300; // 重量(kg)

        private Integer packagingVolume; // 体积(m³)


    }
}

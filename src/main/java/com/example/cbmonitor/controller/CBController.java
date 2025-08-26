package com.example.cbmonitor.controller;


import cn.hutool.core.util.StrUtil;
import com.example.cbmonitor.controller.vo.QuoteSaveVo;
import com.example.cbmonitor.util.cbMonitor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

@RestController
@RequestMapping("/cb")
@Validated
@Slf4j
public class CBController {

    @Autowired
    private cbMonitor monitor;
    Lock lock = new ReentrantLock();


    @PostMapping("/start")
    public Object start(@RequestBody QuoteSaveVo req) {
        if(StrUtil.hasEmpty(req.getCollectionPlaceTitle(), req.getDeliveryPlaceTitle())) {
            return null;
        }
//        if(!StrUtil.equals(req.getShippingType(), "LTL")){
//            String msg = "暂不支持FTL报价";
//            log.error(msg);
//            return msg;
//        }
//        if(CollUtil.size(req.getCargoInfo().getLtl()) != 1){
//            String msg = "暂不支持多件报价";
//            log.error(msg);
//            return msg;
//        }
        boolean flag = false;
        try {
            flag = lock.tryLock(1, TimeUnit.SECONDS);
            String res = monitor.startCbQuotation(req);
            log.info("返回查询结果：{}", res);
            return res;
        }catch (Exception e) {
            log.error("调用模拟器创建失败！！！", e);
            monitor.reload();
        }finally {
            monitor.after(req);
        }
        if(flag){
            lock.unlock();
        }
        return "调用失败！！";

    }

    @GetMapping("/location")
    public Object location(String location, String pos) {
        if(StrUtil.isEmpty(location)) {
            return null;
        }
        boolean flag = false;
        try {
            flag = lock.tryLock(1, TimeUnit.SECONDS);
            return monitor.location(location, pos);
        }catch (Exception e) {
            log.error("调用模拟器创建失败！！！", e);
            monitor.reload();
        }finally {
            monitor.after(null);
        }
        if(flag){
            lock.unlock();
        }
        return "调用失败！！";
    }


}
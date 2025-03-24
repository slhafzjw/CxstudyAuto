package work.slhaf.util;

import cn.hutool.json.JSONUtil;
import com.aliyun.ocr_api20210707.Client;
import com.aliyun.ocr_api20210707.models.RecognizeAdvancedRequest;
import com.aliyun.ocr_api20210707.models.RecognizeAdvancedResponse;
import com.aliyun.tea.TeaException;
import com.aliyun.teautil.models.RuntimeOptions;
import lombok.extern.slf4j.Slf4j;
import work.slhaf.config.Config;
import work.slhaf.pojo.OCRDataInfo;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;

@Slf4j
public class OcrUtil {
    private static Client client;

    private OcrUtil() {}

    public static void load(Config basicConfig) {
        //读取密钥
        String accessKeyId = basicConfig.getOcrConfig().getAccessKeyId();
        String accessKeySecret = basicConfig.getOcrConfig().getAccessKeySecret();
        com.aliyun.teaopenapi.models.Config config = new com.aliyun.teaopenapi.models.Config()
                .setAccessKeyId(accessKeyId)
                .setAccessKeySecret(accessKeySecret);
        config.endpoint = "ocr-api.cn-hangzhou.aliyuncs.com";
        try {
            client = new com.aliyun.ocr_api20210707.Client(config);
        } catch (Exception e) {
            log.error("创建client出错");
            e.printStackTrace();
        }
        log.info("OCR client已创建");

    }

    public static String getContentOfImage(File file) throws FileNotFoundException {
        //设置请求信息
        RecognizeAdvancedRequest recognizeAdvancedRequest = new RecognizeAdvancedRequest()
                .setBody(new FileInputStream(file))
                .setNeedRotate(Boolean.TRUE)
                .setNeedRotate(Boolean.TRUE);

        try {
            //发送请求并处理回应
            RecognizeAdvancedResponse response = client.recognizeAdvancedWithOptions(recognizeAdvancedRequest, new RuntimeOptions());
            OCRDataInfo ocrDataInfo = JSONUtil.toBean(response.getBody().getData(), OCRDataInfo.class);
            if (!ocrDataInfo.getContent().isEmpty()) {
                StringBuilder str = new StringBuilder();
                ocrDataInfo.getPrism_wordsInfo().forEach(prismWordsInfoBean -> {
                    str.append(prismWordsInfoBean.getWord());
                    if (!ocrDataInfo.getPrism_wordsInfo().get(ocrDataInfo.getPrism_wordsInfo().size() - 1).equals(prismWordsInfoBean)) {
                        str.append("\r\n");
                    }
                });
                return str.toString();
            } else {
                return null;
            }
        } catch (TeaException error) {
            // 此处仅做打印展示，请谨慎对待异常处理，在工程项目中切勿直接忽略异常。
            // 错误 message
            log.error(error.getMessage());
            // 诊断地址
            log.error(error.getData().get("Recommend").toString());
            com.aliyun.teautil.Common.assertAsString(error.message);
            return "ERROR";
        } catch (Exception _error) {
            TeaException error = new TeaException(_error.getMessage(), _error);
            // 此处仅做打印展示，请谨慎对待异常处理，在工程项目中切勿直接忽略异常。
            // 错误 message
            log.error(error.getMessage());
            // 诊断地址
            log.error(error.getData().get("Recommend").toString());
            com.aliyun.teautil.Common.assertAsString(error.message);
            return "ERROR";
        }
    }

}

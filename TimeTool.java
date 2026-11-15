package Magent260101;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * @author zhiling
 * @date 2026/10/9  19:20
 * @description
 */
public class TimeTool implements Tool{
    @Override
    public String name() {
        return "日期";
    }

    @Override
    public String desc() {
        return "获取当前本机日期和时间，无需参数。";
    }

    @Override
    public String execute(String input) throws Exception {
        WeatherTool tool=new WeatherTool();
        String city=input.trim();
        if(city.isEmpty()){
            return "请问您想查看哪个城市";
        }
        String citycode=tool.getCityCode(city);
        return tool.getWeatherByCode(citycode);


    }
}

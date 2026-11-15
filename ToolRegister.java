package Magent260101;

import java.util.ArrayList;
import java.util.List;

/**
 * @author zhiling
 * @date 2026/10/9  19:29
 * @description
 */
public class ToolRegister {
    public static List<Tool> getAllTool(){
        List<Tool> tools=new ArrayList<>();
        tools.add(new TimeTool());
        tools.add(new WeatherTool());
        return tools;
    }
}

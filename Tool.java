package Magent260101;

/**
 * @author zhiling
 * @date 2026/10/9  19:15
 * @description
 */
public interface Tool {
    //工具名称
    String name();

    //工具描述：告诉ai去调用什么
    String desc();

    //返回结果
    String execute(String input)throws Exception;

}

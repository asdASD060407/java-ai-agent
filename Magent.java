package Magent260101;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * @author zhiling
 * @date 2026/10/1  22:58
 * @description
 */
public class Magent {
    public String API_KEY = System.getenv("DEEPSEEK_API_KEY");
    public String URL="https://api.deepseek.com/chat/completions";
    StringBuilder stringBuilder=new StringBuilder();//可以不断增加文字
    ObjectMapper mapper = new ObjectMapper();
    HttpClient client = HttpClient.newHttpClient();
     Scanner scanner=new Scanner(System.in);

    public static void main(String[] args) throws Exception {
        Magent magent=new Magent();
        WeatherTool tool=new WeatherTool();
        String result = tool.getWeatherByCode("110000");
        System.out.println(result);


        while (true){
            System.out.print("我:");
            String input= magent.scanner.nextLine();

            if("exit".equals(input)){
                break;
            }


            magent.chat(input);
        }
    }

    public void chat(String prompt) throws Exception {
        String input=buildToolprompt(prompt);
        stringBuilder.append(input);

        String resp=send(stringBuilder.toString()).trim();
        String[] toolArr=resp.split("#",2);
        if(toolArr.length==2){
            String toolName=toolArr[0].trim();
            String argument=toolArr[1].trim();

            for (Tool tool:ToolRegister.getAllTool()){
                if(tool.name().equals(toolName)){
                    String result=tool.execute(argument);

                    System.out.println("AI:"+result);
                    stringBuilder.append("AI:"+result+"\n");
                    return;
                }
            }
        }

        System.out.println("AI:"+resp);
        stringBuilder.append("AI:"+resp+"\n");
    }

    public String send(String prompt) throws IOException, InterruptedException {

        List<HashMap<String, String>> hashMapList = new ArrayList<>();//放外面是因为，不能一直创建，便可以保留对话

            HashMap<String, Object> hm = new HashMap<>();
            hm.put("model", "deepseek-flash");

            //List<HashMap<String, String>> hashMapList = new ArrayList<>();
            HashMap<String, String> msgHM = new HashMap<>();
            msgHM.put("role", "user");
            msgHM.put("content", prompt);
            hashMapList.add(msgHM);

            hm.put("messages", hashMapList);

            //把hm对象转化为json格式的字符数据
            //ObjectMapper mapper = new ObjectMapper();
            String json = mapper.writeValueAsString(hm);

            //给大模型服务端发送请求
            //创建客户端对象
            //HttpClient client = HttpClient.newHttpClient();

            //请求对象
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(URL))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + API_KEY)
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            //发送请求，并获取响应对象
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            //通过响应对象，提取大模型返回值数据
            JsonNode root = mapper.readTree(response.body());

            String msg = root.path("choices").get(0).path("message")
                    .path("content").asText();

            return msg;

    }
    public String buildToolprompt(String prompt){
        StringBuilder builder=new StringBuilder();
        for (Tool tool:ToolRegister.getAllTool()){
            builder.append("工具名: ")
                    .append(tool.name())
                    .append(",工具描述:")
                    .append(tool.desc())
                    .append("\n");
        }
        return """
                你是一个智能助手，可以使用以下工具：
                            %s
                                
                            用户问题：
                            %s
                                
                            回答规则：
                            1. 需要使用工具时，只输出：工具名#参数。
                            2. 工具无需参数时，只输出：工具名#。
                            3. 工具名称必须使用上面列出的名称。
                            4. 不需要工具时，正常回答，尽量简洁。
                """.formatted(builder,prompt);
    }

    //static可以让类也调用方法，就不用创建对象了

    public static String getTime(){
        LocalDateTime localDateTime=LocalDateTime.now();//获取时间和日期

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");//按照固定格式显示

        return localDateTime.format(formatter);

    }

    public String getWeather(String city) throws IOException, InterruptedException {
        JsonNode location = getLocation(city);

        double latitude = location.path("latitude").asDouble();
        double longitude = location.path("longitude").asDouble();

        String weatherUrl = "https://api.open-meteo.com/v1/forecast"
                + "?latitude="+latitude
                +"&longitude="+longitude
                + "&current=temperature_2m,relative_humidity_2m,weather_code"
                + "&timezone=Asia%2FShanghai";

        HttpRequest request= HttpRequest.newBuilder()
                .uri(URI.create(weatherUrl))
                .GET()
                .build();

        HttpResponse <String>response=client.send(request,HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new IOException("天气查询失败：" + response.statusCode());
        }

        JsonNode root=mapper.readTree( response.body());
        JsonNode current=root.path("current");
        if(!current.hasNonNull("temperature_2m")||!current.hasNonNull("relative_humidity_2m")){
            throw new IOException("天气缺少温度湿度数据");
        }

        double temperature=current.path("temperature_2m").asDouble();
        int humidity=current.path("relative_humidity_2m").asInt();
        String time = current.path("time").asText();

        return location.path("name").asText()
                + "，地区：" + location.path("admin1").asText()
                + "，数据时间：" + time
                + "，温度：" + temperature + "℃"
                + "，湿度：" + humidity + "%";

    }

    public JsonNode getLocation(String city) throws IOException, InterruptedException {
        String cityName= URLEncoder.encode(city, StandardCharsets.UTF_8);

        String locationUrl =
                "https://geocoding-api.open-meteo.com/v1/search"
                        + "?name=" + cityName
                        + "&count=1&language=zh&countryCode=CN";
        HttpRequest request= HttpRequest.newBuilder()
                .uri(URI.create(locationUrl))
                .GET()
                .build();
        HttpResponse<String> response=client.send(request,HttpResponse.BodyHandlers.ofString());
        if(response.statusCode()!=200){
            throw new IOException("城市查询失败"+response.statusCode());
        }

        JsonNode results=mapper.readTree(response.body()).path("results");

        if (!results.isArray() || results.isEmpty()) {
            throw new IOException("找不到城市：" + city);
        }

        return results.path(0);

    }

    public String readCode(File file) throws IOException {
        return Files.readString(file.toPath(),StandardCharsets.UTF_8);
    }

    public void listCodeFiles(String folderPath) throws IOException, InterruptedException {
        File folder=new File(folderPath);
        if(!folder.isDirectory()){
            throw new IOException("文件夹不存在:"+folderPath);
        }
        //获取文件夹或者文件位置，存在数组里面
        File[] files=folder.listFiles();

        if(files==null){
            throw new IOException("不存在该文件夹"+folderPath);
        }

        String[] suffixes = {
                ".java", ".py", ".js", ".ts", ".jsx", ".tsx",
                ".html", ".css", ".vue",
                ".c", ".h", ".cpp", ".hpp", ".cs",
                ".go", ".rs", ".php", ".rb", ".kt", ".swift",
                ".sh", ".sql"
        };
        //外层查看文件，内层查看文件名后缀
        for(File file:files){
            if(file.isDirectory()){
                listCodeFiles(file.getAbsolutePath());//反复遍历查找
                continue;
            }
            if(!file.isFile()){
                continue;
            }
            //大写转成小写
            String fileName=file.getName().toLowerCase();

            for(String suffix:suffixes){
                if(fileName.endsWith(suffix)){
                    checkCode(file);
                    break;
                }

            }

        }


    }

    public void checkCode(File file) throws IOException, InterruptedException {
        System.out.println("正在检查："+file.getAbsolutePath());

        String code=readCode(file);
        String codePrompt="""
                     请检查下面的代码是否存在明显错误。
                            文件名：%s
                            源代码：
                            %s
                                
                            回答要求：
                            使用纯文本，不使用 Markdown。
                            不使用星号、反引号或代码围栏。
                            不要重复展示完整源代码，说明尽量简短。
                            每个问题按下面的格式回答，各项单独一行：
                                
                            问题1：
                            位置：函数名或相关代码
                            原因：错误原因
                            建议：如何修改
                                
                            多个问题之间空一行。
                            如果没有明显问题，只回复：未发现明显错误。
                """.formatted(file.getName(), code);

        String result=send(codePrompt);

        System.out.println();
        System.out.println("========== 检查结果 ==========");
        System.out.println();
        System.out.println(result.trim());
        System.out.println("==============================");
        System.out.println();

        System.out.println("是否要生成修改后的代码?(y/n): ");
        String answer=scanner.nextLine();
        //equalsIgnoreCase表示忽略大小写的比较
        if(!answer.equalsIgnoreCase("y")){
            return;
        }

        String fixPrompt = """
        请根据检查结果，修正下面的源代码。

        文件名：
        %s

        原始代码：
        %s

        检查结果：
        %s

        要求：
        只修复指出的问题，保留原有功能。
        返回修改后的完整源代码。
        不要添加解释，不要使用 Markdown 代码围栏。
        """.formatted(file.getName(), code, result);
        String fixedCode=send(fixPrompt);

        System.out.println();
        System.out.println("========== 修改后的代码 ==========");
        System.out.println(fixedCode);
        System.out.println("==================================");
        System.out.println();

        System.out.println("是否保存到原文件?(y/n): ");
        String saveanswer=scanner.nextLine().trim();

        if(!saveanswer.equalsIgnoreCase("y")){
            return;
        }
        //判断是否是空文件，如果是就不保存
        if(fixedCode.isBlank()){
            System.out.println("修改后的代码为空，未保存");
            return;
        }

        //备份原文件
        File backup=new File(file.getAbsolutePath()+".bak");

        if(!backup.exists()){
            Files.copy(file.toPath(),backup.toPath());
        }

        Files.writeString(
                file.toPath(),
                fixedCode,
                StandardCharsets.UTF_8
        );
        System.out.println("已保存:"+file.getAbsolutePath());
        System.out.println("已备份:"+backup.getAbsolutePath());
        }

    }



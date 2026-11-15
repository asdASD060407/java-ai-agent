package Magent260101;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.ObjectCodec;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

/**
 * @author zhiling
 * @date 2026/10/9  20:20
 * @description
 */
public class WeatherTool implements Tool{
    private final ObjectMapper mapper=new ObjectMapper();
    private final HttpClient client=HttpClient.newHttpClient();
    private final String weatherKey=System.getenv("AMAP_WEATHER_KEY");


    @Override
    public String name() {
        return "天气";
    }

    @Override
    public String desc() {
        return "查询中国城市的当前温度和湿度，参数为城市名。"
                + "城市不明确时，先询问用户。";
    }

    @Override
    public String execute(String input) throws Exception {
        String city = input.trim();

        if (city.isEmpty()) {
            return "请问您想查看哪个城市";
        }

        String cityCode = getCityCode(city);
        return getWeatherByCode(cityCode);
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

        HttpResponse<String> response=client.send(request,HttpResponse.BodyHandlers.ofString());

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
    public JsonNode fetchWeather(String cityCode) throws IOException, InterruptedException {
        if(weatherKey==null || weatherKey.isBlank()){
            throw new IOException("无法获取api信息,或者没有配置环境变量");
        }
        String weatherUrl="https://restapi.amap.com/v3/weather/weatherInfo"
                +"?city="+cityCode
                +"&key="+weatherKey
                +"&extensions=base"
                +"&output=JSON";

        HttpRequest request=HttpRequest.newBuilder()
                .uri(URI.create(weatherUrl))
                .GET()
                .build();
        HttpResponse<String> response=client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
        if(response.statusCode()!=200){
            throw new IOException("请求异常:"+response.statusCode());
        }
        JsonNode root=mapper.readTree(response.body());
        if(!"1".equals(root.path("status").asText())){
            throw new IOException(
             "高德查询失败:" + root.path("info").asText()
                     +",错误码:"+root.path("infocode").asText()
            );
        }
        return root;

    }
    public String getWeatherByCode(String cityCode) throws IOException, InterruptedException {
        JsonNode root=fetchWeather(cityCode);
        JsonNode lives=root.path("lives");

        if(!lives.isArray()||lives.isEmpty()){
            throw new IOException("没有天气数据");
        }
        JsonNode weather=lives.path(0);

        String city=weather.path("city").asText();
        String condition=weather.path("weather").asText();
        String temperature=weather.path("temperature").asText();
        String humidity=weather.path("humidity").asText();
        String time = weather.path("reporttime").asText();

        return city + "，" + condition
                + "，温度：" + temperature + "℃"
                + "，湿度：" + humidity + "%"
                + "，数据发布时间：" + time;
    }
    public String getCityCode(String city) throws IOException, InterruptedException {

        if(weatherKey==null || weatherKey.isBlank()){
            throw new IOException("请配置 AMAP_WEATHER_KEY 环境变量");
        }
        String cityName=URLEncoder.encode(
                city.trim(),StandardCharsets.UTF_8
        );
        String locationUrl=
                "https://restapi.amap.com/v3/config/district"
                +"?keywords="+city
                +"&substrict=0"
                +"&extensions=base"
                +"&output=JSON0";

        HttpRequest request=HttpRequest.newBuilder()
                .uri(URI.create(locationUrl))
                .GET()
                .build();

        HttpResponse<String> response=client.send(request,HttpResponse.BodyHandlers.ofString());
        if(response.statusCode()!=200){
            throw new IOException("城市查询请求失败:"+response.statusCode());
        }
        JsonNode root=mapper.readTree(response.body());
        if(!"1".equals(root.path("status").asText())){
            throw new IOException("城市查询失败:"+root.path("info").asText());
        }
        JsonNode districts=root.path("districts");
        if(!districts.isArray()||districts.isEmpty()){
            throw new IOException("找不到该城市:"+city);
        }
        if(districts.size()>1){
            throw new IOException("找到该地区有多个城市,请补全该城市信息");
        }

        String code=districts.path(0).path("ascode").asText();

        if(code.isBlank()){
            throw new IOException("缺少该地区的行政编码");
        }
        return code;


    }

}

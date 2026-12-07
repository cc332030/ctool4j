package com.c332030.ctool4j.core.classes;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.c332030.ctool4j.core.util.CDateUtils;
import com.c332030.ctool4j.core.util.CNumUtils;
import com.c332030.ctool4j.core.util.CStrUtils;
import com.c332030.ctool4j.definition.interfaces.ICValue;
import lombok.CustomLog;
import lombok.experimental.UtilityClass;
import lombok.val;
import org.mapstruct.Named;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Date;

/**
 * <p>
 * Description: CClassConvert
 * </p>
 *
 * <h2>能力目录</h2>
 * <p>{@code CClassConvert} 为类型转换工具类，提供字符串、数值、日期、枚举值之间的转换方法，供 {@code CConvertUtils} 默认注册及 MapStruct 使用：</p>
 * <ul>
 *   <li>布尔：{@code toBoolean}</li>
 *   <li>整数：{@code toInt}（多重载）/{@code intValue}/{@code intStr}</li>
 *   <li>长整数：{@code toLong}/{@code longValue}/{@code longStr}</li>
 *   <li>浮点：{@code toFloat}/{@code floatValue}/{@code floatStr}、{@code toDouble}/{@code doubleValue}/{@code doubleStr}</li>
 *   <li>大数：{@code toBigDecimal}（多重载）/{@code bigDecimalStr}</li>
 *   <li>日期：{@code parseDateTime}/{@code formatDateTime}/{@code toMills}/{@code fromMills}/{@code toDate}/{@code toInstant}</li>
 *   <li>枚举：{@code toEnumIntegerValue}/{@code toEnumStringValue}</li>
 *   <li>通用字符串：{@code objectStr}</li>
 * </ul>
 * <h2>兜底设计</h2>
 * <table border="1">
 *   <caption>兜底行为</caption>
 *   <tr>
 *     <th>场景</th>
 *     <th>兜底行为</th>
 *   </tr>
 *   <tr>
 *     <td>toInt/toLong/toFloat 空/null</td>
 *     <td>返回 null</td>
 *   </tr>
 *   <tr>
 *     <td>toInt/toLong 非法值</td>
 *     <td>抛 NumberFormatException</td>
 *   </tr>
 *   <tr>
 *     <td>toInt(Long) 溢出</td>
 *     <td>返回 null</td>
 *   </tr>
 *   <tr>
 *     <td>intValue/longValue/floatValue 等 null</td>
 *     <td>返回 0</td>
 *   </tr>
 *   <tr>
 *     <td>toBoolean 非法值（非 1/0/true/false，忽略大小写）</td>
 *     <td>返回 null</td>
 *   </tr>
 *   <tr>
 *     <td>objectStr 系列 null</td>
 *     <td>返回 null</td>
 *   </tr>
 * </table>
 * <h2>适用范围</h2>
 * <ul>
 *   <li>数值/日期/字符串/枚举值互转，供 MapStruct 映射与 CConvertUtils 类型转换。</li>
 * </ul>
 * <h2>不适用与边界场景</h2>
 * <ul>
 *   <li>数值字符串非法（如 "1,000"、"abc"）抛 NumberFormatException，调用方需处理或预校验。</li>
 * </ul>
 * <h2>已知限制与取舍</h2>
 * <ul>
 *   <li>数值转换委托 CNumUtils 统一语义；布尔兼容 "1"/"0" 数字形式（Q24）。</li>
 *   <li>toBoolean 只认忽略大小写的 "1"/"0"/"true"/"false"，带空格等非法值返回 null（不静默当 false）。</li>
 * </ul>
 * <h2>设计要点</h2>
 * <p><b>数值转换</b></p>
 * <ul>
 *   <li>{@code toBigDecimal}：字符串/float/double/long/int 多形态；空串返回 null、非法抛 NumberFormatException。</li>
 * </ul>
 * <p><b>日期转换</b></p>
 * <ul>
 *   <li>{@code toMills}/{@code fromMills}：Date 与毫秒互转，null 返回 null。</li>
 *   <li>{@code toDate}/{@code toInstant}：委托 CDateUtils。</li>
 * </ul>
 * <p><b>字符串转换</b></p>
 * <ul>
 *   <li>{@code objectStr}：任意对象转字符串，null 返回 null；{@code booleanStr}/{@code intStr}/{@code longStr}/{@code floatStr}/</li>
 *   <li>{@code doubleStr}/{@code bigDecimalStr} 均委托 objectStr。</li>
 * </ul>
 *
 * @since 2025/4/17
 * @version 1.2
 */
@CustomLog
@UtilityClass
public class CClassConvert {

    /**
     * 解析日期时间字符串为日期
     *
     * @param date 日期时间字符串
     * @return 解析后的日期
     */
    public Date parseDateTime(String date) {
        return DateUtil.parse(date);
    }

    /**
     * 格式化日期为日期时间字符串
     *
     * @param date 日期
     * @return 日期时间字符串
     */
    public String formatDateTime(Date date) {
        return DateUtil.formatDateTime(date);
    }

    /**
     * 日期转毫秒
     *
     * @param date 日期
     * @return 毫秒值，日期为 null 时返回 null
     */
    public Long toMills(Date date) {
        if(null == date) {
            return null;
        }
        return date.getTime();
    }

    /**
     * 毫秒转日期
     *
     * @param mills 毫秒值
     * @return 日期，毫秒为 null 时返回 null
     */
    public Date fromMills(Long mills) {
        if(null == mills) {
            return null;
        }
        return new Date(mills);
    }

    /**
     * Instant 转日期
     *
     * @param instant Instant
     * @return 日期
     */
    public Date toDate(Instant instant) {
        return CDateUtils.toDate(instant);
    }

    /**
     * 日期转 Instant
     *
     * @param date 日期
     * @return Instant
     */
    public Instant toInstant(Date date) {
        return CDateUtils.toInstant(date);
    }

    /**
     * 字符串转布尔值
     * <ul>
     *   <li>只认忽略大小写的 {@code "1"}/{@code "true"}（true）、{@code "0"}/{@code "false"}（false）。</li>
     *   <li>其余值（含 null/空白/带空格）返回 null，不再静默当作 false。</li>
     * </ul>
     *
     * @param str 字符串
     * @return 布尔值；非法值返回 null
     */
    public Boolean toBoolean(String str) {
        if("1".equalsIgnoreCase(str) || "true".equalsIgnoreCase(str)) {
            return true;
        }
        if("0".equalsIgnoreCase(str) || "false".equalsIgnoreCase(str)) {
            return false;
        }
        return null;
    }

    /**
     * 布尔值转字符串
     *
     * @param value 布尔值
     * @return 字符串
     */
    public String booleanStr(Boolean value) {
        return objectStr(value);
    }

    /**
     * 字符串转整数
     * <ul>
     *   <li>空/null/不可用值（如 {@code "null"}）返回 null，其中不可用关键字记 debug 日志。</li>
     *   <li>非法值（如 {@code "1.5"}）抛 NumberFormatException。</li>
     * </ul>
     *
     * @param str 字符串
     * @return 整数
     */
    public Integer toInt(String str) {
        val result = CNumUtils.parseInt(str);
        if(null == result && null != str && CStrUtils.NOT_AVAILABLE_STRINGS.contains(CStrUtils.trim(str))) {
            log.debug("字符串转 int：\"null\" 等不可用值，返回 null：{}", str);
        }
        return result;
    }

    /**
     * int 转整数
     *
     * @param value int 值
     * @return 整数
     */
    public Integer toInt(int value) {
        return value;
    }

    /**
     * long 转整数
     *
     * @param value long 值
     * @return 整数
     */
    public Integer toInt(long value) {
        return CNumUtils.toInt(value);
    }

    /**
     * Long 转整数
     * <ul>
     *   <li>溢出时返回 null，并记 error 日志。</li>
     * </ul>
     *
     * @param value Long 值
     * @return 整数；溢出返回 null
     */
    public Integer toInt(Long value) {
        val intValue = CNumUtils.toInt(value);
        if(null == intValue && null != value) {
            log.error("Long 转 int 溢出，返回 null：{}", value);
        }
        return intValue;
    }

    /**
     * 整数转字符串
     *
     * @param value 整数
     * @return 字符串
     */
    public String intStr(Integer value) {
        return objectStr(value);
    }

    /**
     * Long 转 int
     * <ul>
     *   <li>{@code intValue(Long)}：null 返回 0。</li>
     * </ul>
     *
     * @param value Long 值
     * @return int 值
     */
    public int intValue(Long value) {
        val intValue = CNumUtils.toInt(value);
        if(null == intValue) {
            if(null != value) {
                log.error("Long 转 int 溢出，返回 0：{}", value);
            }
            return 0;
        }
        return intValue;
    }

    /**
     * 字符串转长整数
     *
     * @param str 字符串
     * @return 长整数
     */
    public Long toLong(String str) {
        return CNumUtils.parseLong(str);
    }

    /**
     * int 转长整数
     *
     * @param value int 值
     * @return 长整数
     */
    public Long toLong(int value) {
        return (long) value;
    }

    /**
     * Integer 转长整数
     *
     * @param value Integer 值
     * @return 长整数
     */
    public Long toLong(Integer value) {
        return CNumUtils.toLong(value);
    }

    /**
     * long 转长整数
     *
     * @param value long 值
     * @return 长整数
     */
    public Long toLong(long value) {
        return value;
    }

    /**
     * Integer 转 long
     *
     * @param value Integer 值
     * @return long 值
     */
    public long longValue(Integer value) {

        if(null == value) {
            return 0;
        }
        return value.longValue();
    }

    /**
     * 长整数转字符串
     *
     * @param value 长整数
     * @return 字符串
     */
    public String longStr(Long value) {
        return objectStr(value);
    }

    /**
     * 字符串转浮点数
     * <ul>
     *   <li>NaN/Infinity（含 {@code "1e400"} 溢出）返回 0，并记 error 日志。</li>
     * </ul>
     *
     * @param value 字符串
     * @return 浮点数
     */
    public Float toFloat(String value) {
        if(null == value) {
            return null;
        }
        val result = CNumUtils.parse(value, Float::parseFloat);
        if(null != result && (Float.isNaN(result) || Float.isInfinite(result))) {
            log.error("字符串转 float：非法浮点值，返回 0：{}", value);
            return 0f;
        }
        return result;
    }

    /**
     * 字符串转 float
     *
     * @param value 字符串
     * @return float 值
     */
    public float floatValue(String value) {
        val valueNullable = toFloat(value);
        if(null == valueNullable) {
            return 0;
        }
        return valueNullable;
    }

    /**
     * BigDecimal 转 float
     * <ul>
     *   <li>溢出（结果为 Infinity）时返回 0，并记 error 日志。</li>
     * </ul>
     *
     * @param value BigDecimal
     * @return float 值
     */
    public float floatValue(BigDecimal value) {
        if(null == value) {
            return 0;
        }
        float result = value.floatValue();
        if(Float.isInfinite(result)) {
            log.error("BigDecimal 转 float 溢出，返回 0：{}", value);
            return 0;
        }
        return result;
    }

    /**
     * 浮点数转字符串
     *
     * @param value 浮点数
     * @return 字符串
     */
    public String floatStr(Float value) {
        return objectStr(value);
    }

    /**
     * 字符串转双精度浮点数
     * <ul>
     *   <li>NaN/Infinity（含 {@code "1e400"} 溢出）返回 0，并记 error 日志。</li>
     * </ul>
     *
     * @param value 字符串
     * @return 双精度浮点数
     */
    public Double toDouble(String value) {
        if(null == value) {
            return null;
        }
        val result = CNumUtils.parse(value, Double::parseDouble);
        if(null != result && (Double.isNaN(result) || Double.isInfinite(result))) {
            log.error("字符串转 double：非法浮点值，返回 0：{}", value);
            return 0d;
        }
        return result;
    }

    /**
     * 字符串转 double
     *
     * @param value 字符串
     * @return double 值
     */
    public double doubleValue(String value) {
        val valueNullable = toDouble(value);
        if(null == valueNullable) {
            return 0;
        }
        return valueNullable;
    }

    /**
     * Float 转 double
     * <ul>
     *   <li>经 {@code Float.toString} 桥接，避免二进制尾巴（如 0.1f → 0.10000000149011612）。</li>
     * </ul>
     *
     * @param value Float 值
     * @return double 值
     */
    public double doubleValue(Float value) {
        if(null == value) {
            return 0;
        }
        return Double.parseDouble(Float.toString(value));
    }

    /**
     * BigDecimal 转 double
     * <ul>
     *   <li>溢出（结果为 Infinity）时返回 0，并记 error 日志。</li>
     * </ul>
     *
     * @param value BigDecimal
     * @return double 值
     */
    public double doubleValue(BigDecimal value) {
        if(null == value) {
            return 0;
        }
        double result = value.doubleValue();
        if(Double.isInfinite(result)) {
            log.error("BigDecimal 转 double 溢出，返回 0：{}", value);
            return 0;
        }
        return result;
    }

    /**
     * 双精度浮点数转字符串
     *
     * @param value 双精度浮点数
     * @return 字符串
     */
    public String doubleStr(Double value) {
        return objectStr(value);
    }

    /**
     * int 转 BigDecimal
     *
     * @param value int 值
     * @return BigDecimal
     */
    public BigDecimal toBigDecimal(int value) {
        return new BigDecimal(value);
    }

    /**
     * Integer 转 BigDecimal
     *
     * @param value Integer 值
     * @return BigDecimal，值为 null 时返回 null
     */
    public BigDecimal toBigDecimal(Integer value) {
        if(null == value) {
            return null;
        }
        return new BigDecimal(value);
    }

    /**
     * long 转 BigDecimal
     *
     * @param value long 值
     * @return BigDecimal
     */
    public BigDecimal toBigDecimal(long value) {
        return new BigDecimal(value);
    }

    /**
     * Long 转 BigDecimal
     *
     * @param value Long 值
     * @return BigDecimal，值为 null 时返回 null
     */
    public BigDecimal toBigDecimal(Long value) {
        if(null == value) {
            return null;
        }
        return new BigDecimal(value);
    }

    /**
     * float 转 BigDecimal
     *
     * @param value float 值
     * @return BigDecimal
     */
    public BigDecimal toBigDecimal(float value) {
        return toBigDecimal(String.valueOf(value));
    }

    /**
     * Float 转 BigDecimal
     *
     * @param value Float 值
     * @return BigDecimal，值为 null 时返回 null
     */
    public BigDecimal toBigDecimal(Float value) {
        if(null == value) {
            return null;
        }
        return toBigDecimal(value.floatValue());
    }

    /**
     * double 转 BigDecimal
     *
     * @param value double 值
     * @return BigDecimal
     */
    public BigDecimal toBigDecimal(double value) {
        return toBigDecimal(String.valueOf(value));
    }

    /**
     * Double 转 BigDecimal
     *
     * @param value Double 值
     * @return BigDecimal，值为 null 时返回 null
     */
    public BigDecimal toBigDecimal(Double value) {
        if(null == value) {
            return null;
        }
        return toBigDecimal(value.doubleValue());
    }

    /**
     * 字符串转 BigDecimal
     * <ul>
     *   <li>经 {@code CStrUtils.convertAvailable} 清洗（trim/剥引号/关键字视为空），与 toInt 等口径一致。</li>
     * </ul>
     *
     * @param value 字符串
     * @return BigDecimal，字符串为空/不可用值时返回 null
     */
    public BigDecimal toBigDecimal(String value) {
        return CStrUtils.convertAvailable(value, BigDecimal::new);
    }

    /**
     * BigDecimal 转字符串
     *
     * @param value BigDecimal
     * @return 字符串
     */
    public String bigDecimalStr(BigDecimal value) {
        return objectStr(value);
    }

    /**
     * 枚举转其整数值
     *
     * @param value 枚举
     * @return 枚举的整数值，为 null 时返回 null
     */
    @Named("toEnumIntegerValue")
    public Integer toEnumIntegerValue(ICValue<Integer> value) {
        if(null == value) {
            return null;
        }
        return value.getValue();
    }

    /**
     * 枚举转其字符串值
     *
     * @param value 枚举
     * @return 枚举的字符串值，为 null 时返回 null
     */
    @Named("toEnumStringValue")
    public String toEnumStringValue(ICValue<String> value) {
        if(null == value) {
            return null;
        }
        return value.getValue();
    }

//    public Long toCent(BigDecimal value) {
//        return null;
//    }
//
//    public BigDecimal toYuan(Integer value) {
//        return null;
//    }
//
//    public BigDecimal toYuan(Long value) {
//        return null;
//    }

    /**
     * 对象转字符串
     *
     * @param value 对象
     * @return 字符串，为 null 时返回 null
     */
    public String objectStr(Object value) {
        return StrUtil.toStringOrNull(value);
    }

}

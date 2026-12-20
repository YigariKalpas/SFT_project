package com.didian.common;
public class BizException extends RuntimeException { public final int code; public final Object data;
 public BizException(int code,String msg){ this(code,msg,null); }
 public BizException(int code,String msg,Object data){ super(msg); this.code=code; this.data=data; } }

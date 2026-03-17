package com.codingshuttle.projects.lovable_clone.dto.auth;
//recored is special type of class , that introducwd after java 16, in this all field are
//immutable by default(i.e private, final,getter only not sertter, constructor,allargscontructos, hascode ,string)


 public record AuthResponse(
         String token,UserProfileResponse user
 ) {
}

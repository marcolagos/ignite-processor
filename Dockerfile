FROM amazoncorretto:21.0.8-al2023

RUN yum update -y && \
    yum install -y python3 python3-pip && \
    yum clean all

RUN pip3 install unstructured

RUN mkdir -p /tmp/llama && chmod 777 /tmp/llama

WORKDIR /app

COPY ignite-processor/target/ignite-processor-*.jar app.jar

COPY ignite-processor/src/main/java/com/ignite/processor/parser/helper/llama_parser.py \
     ignite-processor/src/main/java/com/ignite/processor/parser/helper/llama_parser.py

ENTRYPOINT ["java", "-jar", "app.jar"]
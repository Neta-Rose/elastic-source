ARG ES_VERSION
FROM docker.elastic.co/elasticsearch/elasticsearch:${ES_VERSION}

ARG PLUGIN_ZIP
USER root

# Copy the built plugin zip into the image
COPY ${PLUGIN_ZIP} /tmp/plugin.zip

# Install plugin from file
RUN /usr/share/elasticsearch/bin/elasticsearch-plugin install --batch file:///tmp/plugin.zip \
    && rm -f /tmp/plugin.zip

USER elasticsearch

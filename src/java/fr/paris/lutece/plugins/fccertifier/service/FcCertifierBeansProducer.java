/*
 * Copyright (c) 2002-2023, Mairie de Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.fccertifier.service;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import fr.paris.lutece.plugins.fccertifier.dataclient.UserDataClient;
import fr.paris.lutece.plugins.identityquality.v3.web.rs.service.HttpApiManagerAccessTransport;
import fr.paris.lutece.plugins.identityquality.v3.web.rs.service.IdentityQualityTransportRest;
import fr.paris.lutece.plugins.identityquality.v3.web.service.IIdentityQualityTransportProvider;
import fr.paris.lutece.plugins.identityquality.v3.web.service.IdentityQualityService;
import fr.paris.lutece.plugins.identitystore.v3.business.IHttpTransportProvider;
import fr.paris.lutece.plugins.identitystore.v3.web.rs.service.HttpAccessTransport;
import fr.paris.lutece.plugins.identitystore.v3.web.rs.service.IdentityTransportRest;
import fr.paris.lutece.plugins.identitystore.v3.web.service.IIdentityTransportProvider;
import fr.paris.lutece.plugins.identitystore.v3.web.service.IdentityService;
import fr.paris.lutece.plugins.oauth2.business.AuthClientConf;
import fr.paris.lutece.plugins.oauth2.business.AuthServerConf;
import fr.paris.lutece.plugins.oauth2.jwt.JWTParser;
import fr.paris.lutece.portal.service.util.CdiHelper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Named;

/**
 * Produces the beans that the Spring context fccertifier_context.xml declared in v7, with the same names, configured by
 * the fccertifier.* properties. A reference to another bean is a bean name read from the configuration. One name
 * changed: the v7 fccertifier.identityQualityService.httpTransport is fccertifier.identityQuality.httpTransport, since
 * CDI refuses a bean name that is a prefix of another one (WELD-001415, fccertifier.identityQualityService).
 */
@ApplicationScoped
public class FcCertifierBeansProducer
{
    public static final String BEAN_DATA_CLIENT_USER = "fccertifier.dataClientUser";
    public static final String BEAN_IDENTITYSTORE_TRANSPORT = "fccertifier.identitystore.httpAccessTransport";
    public static final String BEAN_IDENTITY_TRANSPORT_REST = "fccertifier.identity.httpAccess";
    public static final String BEAN_IDENTITYSTORE_SERVICE = "fccertifier.identitystore.service";
    public static final String BEAN_IDENTITY_QUALITY_TRANSPORT = "fccertifier.identityQuality.httpTransport";
    public static final String BEAN_IDENTITY_QUALITY_TRANSPORT_REST = "fccertifier.identityQualityTransportRest";
    public static final String BEAN_IDENTITY_QUALITY_SERVICE = "fccertifier.identityQualityService";
    public static final String DATA_CLIENT_USER_NAME = "user";
    private static final String DEFAULT_SERVER = "oauth2-franceconnect.server";
    private static final String DEFAULT_CLIENT = "oauth2-franceconnect.client";
    private static final String DEFAULT_JWT_PARSER = "oauth2.jjwtJWTParser";
    private static final String SEPARATOR = ",";

    /**
     * Produces the data client user, which reads the FranceConnect identity of the user to certify.
     *
     * @param dataServerUri
     *            the user info end point
     * @param tokenMethod
     *            how the token is sent
     * @param scopes
     *            the scopes, comma separated
     * @param acrValues
     *            the ACR values (eIDAS level), comma separated
     * @param server
     *            the name of the authorization server bean
     * @param client
     *            the name of the client bean
     * @param jwtParser
     *            the name of the JWT parser bean
     * @param bDefault
     *            true if this data client is the default one
     * @return the data client
     */
    @Produces
    @ApplicationScoped
    @Named( BEAN_DATA_CLIENT_USER )
    public UserDataClient produceUserDataClient( @ConfigProperty( name = "fccertifier.dataclient.user.dataServerUri" ) Optional<String> dataServerUri,
            @ConfigProperty( name = "fccertifier.dataclient.user.tokenMethod" ) Optional<String> tokenMethod,
            @ConfigProperty( name = "fccertifier.dataclient.user.scopes" ) Optional<String> scopes,
            @ConfigProperty( name = "fccertifier.dataclient.user.acrValues" ) Optional<String> acrValues,
            @ConfigProperty( name = "fccertifier.dataclient.user.server" ) Optional<String> server,
            @ConfigProperty( name = "fccertifier.dataclient.user.client" ) Optional<String> client,
            @ConfigProperty( name = "fccertifier.dataclient.user.jwtParser" ) Optional<String> jwtParser,
            @ConfigProperty( name = "fccertifier.dataclient.user.default", defaultValue = "false" ) boolean bDefault )
    {
        UserDataClient dataClient = new UserDataClient( );
        dataClient.setName( DATA_CLIENT_USER_NAME );
        dataServerUri.ifPresent( dataClient::setDataServerUri );
        tokenMethod.ifPresent( dataClient::setTokenMethod );
        Set<String> setScopes = toSet( scopes );
        if ( !setScopes.isEmpty( ) )
        {
            dataClient.setScope( setScopes );
        }
        Set<String> setAcrValues = toSet( acrValues );
        if ( !setAcrValues.isEmpty( ) )
        {
            dataClient.setAcrValuesSet( setAcrValues );
        }
        dataClient.setDefault( bDefault );
        dataClient.setAuthServerConf( CdiHelper.getReference( AuthServerConf.class, server.orElse( DEFAULT_SERVER ) ) );
        dataClient.setAuthClientConf( CdiHelper.getReference( AuthClientConf.class, client.orElse( DEFAULT_CLIENT ) ) );
        dataClient.setJWTParser( CdiHelper.getReference( JWTParser.class, jwtParser.orElse( DEFAULT_JWT_PARSER ) ) );

        return dataClient;
    }

    /**
     * Produces the HTTP transport to the identity store.
     *
     * @param apiEndPointUrl
     *            the end point of the identity store API
     * @return the transport
     */
    @Produces
    @ApplicationScoped
    @Named( BEAN_IDENTITYSTORE_TRANSPORT )
    public IHttpTransportProvider produceIdentityStoreTransport(
            @ConfigProperty( name = "fccertifer.identity.identitystore.ApiEndPointUrl" ) Optional<String> apiEndPointUrl )
    {
        HttpAccessTransport transport = new HttpAccessTransport( );
        apiEndPointUrl.ifPresent( transport::setApiEndPointUrl );

        return transport;
    }

    /**
     * Produces the REST transport of the identity store.
     *
     * @param transport
     *            the name of the HTTP transport bean
     * @return the REST transport
     */
    @Produces
    @ApplicationScoped
    @Named( BEAN_IDENTITY_TRANSPORT_REST )
    public IIdentityTransportProvider produceIdentityTransportRest( @ConfigProperty( name = "fccertifier.identity.httpAccess.transport" ) Optional<String> transport )
    {
        return new IdentityTransportRest( CdiHelper.getReference( IHttpTransportProvider.class,
                transport.orElse( BEAN_IDENTITYSTORE_TRANSPORT ) ) );
    }

    /**
     * Produces the identity store service.
     *
     * @param transport
     *            the name of the REST transport bean
     * @return the service
     */
    @Produces
    @ApplicationScoped
    @Named( BEAN_IDENTITYSTORE_SERVICE )
    public IdentityService produceIdentityService( @ConfigProperty( name = "fccertifier.identitystore.service.transport" ) Optional<String> transport )
    {
        return new IdentityService( CdiHelper.getReference( IIdentityTransportProvider.class, transport.orElse( BEAN_IDENTITY_TRANSPORT_REST ) ) );
    }

    /**
     * Produces the HTTP transport to the identity quality API, through the API manager.
     *
     * @param apiEndPointUrl
     *            the end point of the API
     * @param accessManagerEndPointUrl
     *            the end point of the API manager
     * @param accessManagerCredentials
     *            the credentials of the API manager
     * @return the transport
     */
    @Produces
    @ApplicationScoped
    @Named( BEAN_IDENTITY_QUALITY_TRANSPORT )
    public IHttpTransportProvider produceIdentityQualityTransport(
            @ConfigProperty( name = "mydashboard.identity.identitystore.ApiEndPointUrl" ) Optional<String> apiEndPointUrl,
            @ConfigProperty( name = "mydashboard.identity.identitystore.AccessManagerEndPointUrl" ) Optional<String> accessManagerEndPointUrl,
            @ConfigProperty( name = "mydashboard.identity.identitystore.AccessManagerCredential" ) Optional<String> accessManagerCredentials )
    {
        HttpApiManagerAccessTransport transport = new HttpApiManagerAccessTransport( );
        apiEndPointUrl.ifPresent( transport::setApiEndPointUrl );
        accessManagerEndPointUrl.ifPresent( transport::setAccessManagerEndPointUrl );
        accessManagerCredentials.ifPresent( transport::setAccessManagerCredentials );

        return transport;
    }

    /**
     * Produces the REST transport of the identity quality API.
     *
     * @param transport
     *            the name of the HTTP transport bean
     * @return the REST transport
     */
    @Produces
    @ApplicationScoped
    @Named( BEAN_IDENTITY_QUALITY_TRANSPORT_REST )
    public IIdentityQualityTransportProvider produceIdentityQualityTransportRest(
            @ConfigProperty( name = "fccertifier.identityQualityTransportRest.transport" ) Optional<String> transport )
    {
        return new IdentityQualityTransportRest( CdiHelper.getReference( IHttpTransportProvider.class,
                transport.orElse( BEAN_IDENTITY_QUALITY_TRANSPORT ) ) );
    }

    /**
     * Produces the identity quality service.
     *
     * @param transport
     *            the name of the REST transport bean
     * @return the service
     */
    @Produces
    @ApplicationScoped
    @Named( BEAN_IDENTITY_QUALITY_SERVICE )
    public IdentityQualityService produceIdentityQualityService( @ConfigProperty( name = "fccertifier.identityQualityService.transport" ) Optional<String> transport )
    {
        return new IdentityQualityService( CdiHelper.getReference( IIdentityQualityTransportProvider.class,
                transport.orElse( BEAN_IDENTITY_QUALITY_TRANSPORT_REST ) ) );
    }

    /**
     * Splits a comma separated value into a set of trimmed, non empty values.
     *
     * @param value
     *            the value
     * @return the values, empty when the value is absent
     */
    static Set<String> toSet( Optional<String> value )
    {
        Set<String> setValues = new LinkedHashSet<>( );
        value.ifPresent( strValue -> Arrays.stream( strValue.split( SEPARATOR ) ).map( String::trim ).filter( s -> !s.isEmpty( ) )
                .forEach( setValues::add ) );
        return setValues;
    }
}

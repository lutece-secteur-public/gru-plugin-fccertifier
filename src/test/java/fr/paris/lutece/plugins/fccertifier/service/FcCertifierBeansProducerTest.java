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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.identitystore.v3.business.IHttpTransportProvider;

/**
 * The transports the producer builds from the configuration, as the Spring context of v7 declared them. The beans that
 * reference other beans by name need a container: the e2e bench covers them.
 */
public class FcCertifierBeansProducerTest
{
    private final FcCertifierBeansProducer _producer = new FcCertifierBeansProducer( );

    @Test
    public void testIdentityStoreTransport( )
    {
        IHttpTransportProvider transport = _producer.produceIdentityStoreTransport( Optional.of( "http://localhost:8080/lutece/rest/identitystore" ) );

        assertInstanceOf( fr.paris.lutece.plugins.identitystore.v3.web.rs.service.HttpAccessTransport.class, transport );
        assertEquals( "http://localhost:8080/lutece/rest/identitystore", transport.getApiEndPointUrl( ) );
    }

    @Test
    public void testIdentityQualityTransportGoesThroughTheApiManager( )
    {
        IHttpTransportProvider transport = _producer.produceIdentityQualityTransport( Optional.of( "https://api/identitystore" ), Optional.of( "https://api/token" ),
                Optional.of( "id:secret" ) );

        assertInstanceOf( fr.paris.lutece.plugins.identityquality.v3.web.rs.service.HttpApiManagerAccessTransport.class, transport );
        assertEquals( "https://api/identitystore", transport.getApiEndPointUrl( ) );
    }

    @Test
    public void testCommaSeparatedValues( )
    {
        assertEquals( List.of( "openid", "identite_pivot", "email" ),
                List.copyOf( FcCertifierBeansProducer.toSet( Optional.of( "openid, identite_pivot,,email " ) ) ) );
        assertTrue( FcCertifierBeansProducer.toSet( Optional.empty( ) ).isEmpty( ) );
    }
}
